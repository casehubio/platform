package io.casehub.platform.authn.social;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtClientSecretTest {

    private static final KeyPair KEY_PAIR = generateKeyPair();

    private static KeyPair generateKeyPair() {
        try {
            var gen = KeyPairGenerator.getInstance("EC");
            gen.initialize(new ECGenParameterSpec("secp256r1"));
            return gen.generateKeyPair();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void resolveProducesValidJwtWithCorrectClaims() {
        var strategy = new JwtClientSecret(
                "com.example.app", "TEAM123", "KEY456",
                (ECPrivateKey) KEY_PAIR.getPrivate(),
                "https://appleid.apple.com", 15552000);

        String jwt = strategy.resolve();

        String[] parts = jwt.split("\\.");
        assertThat(parts).hasSize(3);

        Map<String, Object> header = JwtUtils.parseHeader(jwt);
        assertThat(header.get("alg")).isEqualTo("ES256");
        assertThat(header.get("kid")).isEqualTo("KEY456");

        Map<String, Object> claims = JwtUtils.parsePayload(jwt);
        assertThat(claims.get("iss")).isEqualTo("TEAM123");
        assertThat(claims.get("sub")).isEqualTo("com.example.app");
        assertThat(claims.get("aud")).isEqualTo("https://appleid.apple.com");
        assertThat(claims).containsKey("iat");
        assertThat(claims).containsKey("exp");
        long iat = ((Number) claims.get("iat")).longValue();
        long exp = ((Number) claims.get("exp")).longValue();
        assertThat(exp - iat).isEqualTo(15552000);
    }

    @Test
    void resolveProducesVerifiableSignature() throws Exception {
        var strategy = new JwtClientSecret(
                "com.example.app", "TEAM123", "KEY456",
                (ECPrivateKey) KEY_PAIR.getPrivate(),
                "https://appleid.apple.com", 15552000);

        String jwt = strategy.resolve();
        String[] parts = jwt.split("\\.");
        byte[] signedContent = (parts[0] + "." + parts[1]).getBytes();
        byte[] signatureBytes = Base64.getUrlDecoder().decode(parts[2]);

        byte[] derSig = JwtClientSecret.p1363ToDer(signatureBytes);
        Signature verifier = Signature.getInstance("SHA256withECDSA");
        verifier.initVerify(KEY_PAIR.getPublic());
        verifier.update(signedContent);
        assertThat(verifier.verify(derSig)).isTrue();
    }

    @Test
    void resolveGeneratesFreshJwtEachCall() {
        var strategy = new JwtClientSecret(
                "com.example.app", "TEAM123", "KEY456",
                (ECPrivateKey) KEY_PAIR.getPrivate(),
                "https://appleid.apple.com", 15552000);

        String jwt1 = strategy.resolve();
        String jwt2 = strategy.resolve();
        assertThat(jwt1).isNotEqualTo(jwt2);
    }

    @Test
    void constructorRejectsNullTeamId() {
        assertThatThrownBy(() -> new JwtClientSecret(
                "app", null, "key", (ECPrivateKey) KEY_PAIR.getPrivate(),
                "https://appleid.apple.com", 15552000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("teamId");
    }

    @Test
    void constructorRejectsNullKeyId() {
        assertThatThrownBy(() -> new JwtClientSecret(
                "app", "team", null, (ECPrivateKey) KEY_PAIR.getPrivate(),
                "https://appleid.apple.com", 15552000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("keyId");
    }

    @Test
    void constructorRejectsNullAudience() {
        assertThatThrownBy(() -> new JwtClientSecret(
                "app", "team", "key", (ECPrivateKey) KEY_PAIR.getPrivate(),
                null, 15552000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("audience");
    }

    @Test
    void loadPrivateKeyHandlesPkcs8Pem() {
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(
                        KEY_PAIR.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----";

        var key = JwtClientSecret.loadPrivateKey(pem);
        assertThat(key.getAlgorithm()).isEqualTo("EC");
    }

    @Test
    void loadPrivateKeyRejectsBlanks() {
        assertThatThrownBy(() -> JwtClientSecret.loadPrivateKey(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JwtClientSecret.loadPrivateKey(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
