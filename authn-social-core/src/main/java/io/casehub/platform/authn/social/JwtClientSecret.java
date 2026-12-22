package io.casehub.platform.authn.social;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;

public final class JwtClientSecret implements ClientSecretStrategy {

    private final String clientId;
    private final String teamId;
    private final String keyId;
    private final ECPrivateKey privateKey;
    private final String audience;
    private final long expirySeconds;

    public JwtClientSecret(String clientId, String teamId, String keyId,
                           ECPrivateKey privateKey, String audience, long expirySeconds) {
        if (clientId == null || clientId.isBlank())
            throw new IllegalArgumentException("clientId is required");
        if (teamId == null || teamId.isBlank())
            throw new IllegalArgumentException("teamId is required");
        if (keyId == null || keyId.isBlank())
            throw new IllegalArgumentException("keyId is required");
        if (privateKey == null)
            throw new IllegalArgumentException("privateKey is required");
        if (audience == null || audience.isBlank())
            throw new IllegalArgumentException("audience is required");
        this.clientId = clientId;
        this.teamId = teamId;
        this.keyId = keyId;
        this.privateKey = privateKey;
        this.audience = audience;
        this.expirySeconds = expirySeconds;
    }

    @Override
    public String resolve() {
        try {
            long now = Instant.now().getEpochSecond();
            String header = "{\"alg\":\"ES256\",\"kid\":\"" + keyId + "\"}";
            String claims = "{\"iss\":\"" + teamId + "\",\"sub\":\"" + clientId
                    + "\",\"aud\":\"" + audience
                    + "\",\"iat\":" + now + ",\"exp\":" + (now + expirySeconds) + "}";

            var encoder = Base64.getUrlEncoder().withoutPadding();
            String headerB64 = encoder.encodeToString(header.getBytes(StandardCharsets.UTF_8));
            String claimsB64 = encoder.encodeToString(claims.getBytes(StandardCharsets.UTF_8));
            String signingInput = headerB64 + "." + claimsB64;

            Signature sig = Signature.getInstance("SHA256withECDSA");
            sig.initSign(privateKey);
            sig.update(signingInput.getBytes(StandardCharsets.UTF_8));
            byte[] derBytes = sig.sign();
            byte[] p1363 = derToP1363(derBytes);

            return signingInput + "." + encoder.encodeToString(p1363);
        } catch (Exception e) {
            throw new OAuthException("Failed to generate JWT client secret: " + e.getMessage(), e);
        }
    }

    static byte[] derToP1363(byte[] der) {
        int offset = 2;
        int rLen = der[offset + 1] & 0xFF;
        int rOffset = offset + 2;
        int sLen = der[rOffset + rLen + 1] & 0xFF;
        int sOffset = rOffset + rLen + 2;

        byte[] result = new byte[64];
        int rStart = (rLen == 33) ? 1 : 0;
        int rCopy = rLen - rStart;
        System.arraycopy(der, rOffset + rStart, result, 32 - rCopy, rCopy);
        int sStart = (sLen == 33) ? 1 : 0;
        int sCopy = sLen - sStart;
        System.arraycopy(der, sOffset + sStart, result, 64 - sCopy, sCopy);
        return result;
    }

    static byte[] p1363ToDer(byte[] p1363) {
        byte[] r = trimLeadingZeros(p1363, 0, 32);
        byte[] s = trimLeadingZeros(p1363, 32, 32);
        if (r.length > 0 && (r[0] & 0x80) != 0) r = prepend(0, r);
        if (s.length > 0 && (s[0] & 0x80) != 0) s = prepend(0, s);
        byte[] der = new byte[6 + r.length + s.length];
        der[0] = 0x30;
        der[1] = (byte) (der.length - 2);
        der[2] = 0x02;
        der[3] = (byte) r.length;
        System.arraycopy(r, 0, der, 4, r.length);
        der[4 + r.length] = 0x02;
        der[5 + r.length] = (byte) s.length;
        System.arraycopy(s, 0, der, 6 + r.length, s.length);
        return der;
    }

    private static byte[] trimLeadingZeros(byte[] src, int offset, int len) {
        int start = offset;
        while (start < offset + len - 1 && src[start] == 0) start++;
        byte[] out = new byte[offset + len - start];
        System.arraycopy(src, start, out, 0, out.length);
        return out;
    }

    private static byte[] prepend(int b, byte[] arr) {
        byte[] out = new byte[arr.length + 1];
        out[0] = (byte) b;
        System.arraycopy(arr, 0, out, 1, arr.length);
        return out;
    }

    public static PrivateKey loadPrivateKey(String pem) {
        if (pem == null || pem.isBlank()) {
            throw new IllegalArgumentException("privateKey is required");
        }
        try {
            String stripped = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
            byte[] der = Base64.getDecoder().decode(stripped);
            KeyFactory kf = KeyFactory.getInstance("EC");
            if (pem.contains("BEGIN EC PRIVATE KEY")) {
                byte[] pkcs8Header = new byte[]{
                    0x30, (byte)(der.length + 26),
                    0x02, 0x01, 0x00,
                    0x30, 0x13,
                      0x06, 0x07, 0x2a, (byte)0x86, 0x48, (byte)0xce, 0x3d, 0x02, 0x01,
                      0x06, 0x08, 0x2a, (byte)0x86, 0x48, (byte)0xce, 0x3d, 0x03, 0x01, 0x07,
                    0x04, (byte)der.length
                };
                byte[] pkcs8 = new byte[pkcs8Header.length + der.length];
                System.arraycopy(pkcs8Header, 0, pkcs8, 0, pkcs8Header.length);
                System.arraycopy(der, 0, pkcs8, pkcs8Header.length, der.length);
                return kf.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
            }
            return kf.generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to load EC private key: " + e.getMessage(), e);
        }
    }

    public static ClientSecretStrategy buildStrategy(
            JwtClientSecretDescriptor descriptor,
            String clientId,
            String configPrivateKey,
            String configTeamId,
            String configKeyId) {
        if (configPrivateKey == null || configPrivateKey.isBlank()) {
            throw new IllegalArgumentException(
                    "privateKey is required when clientSecretStrategy type is 'jwt'");
        }
        if (descriptor.algorithm() != null && !"ES256".equals(descriptor.algorithm())) {
            throw new IllegalArgumentException(
                    "Unsupported JWT algorithm: " + descriptor.algorithm() + " (only ES256 is supported)");
        }
        String teamId = descriptor.teamId() != null ? descriptor.teamId() : configTeamId;
        String keyId = descriptor.keyId() != null ? descriptor.keyId() : configKeyId;
        long expiry = descriptor.expirySeconds() != null ? descriptor.expirySeconds() : 15552000L;
        return new JwtClientSecret(clientId, teamId, keyId,
                (ECPrivateKey) loadPrivateKey(configPrivateKey),
                descriptor.audience(), expiry);
    }

    public record JwtClientSecretDescriptor(
            String type,
            String algorithm,
            String teamId,
            String keyId,
            String audience,
            Long expirySeconds
    ) {}
}
