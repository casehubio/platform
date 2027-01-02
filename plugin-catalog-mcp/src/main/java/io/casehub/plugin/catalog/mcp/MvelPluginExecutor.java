package io.casehub.plugin.catalog.mcp;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.casehub.plugin.manifest.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.mvel3.Evaluator;
import org.mvel3.MVEL;
import org.mvel3.Type;
import org.mvel3.transpiler.context.Declaration;

import java.time.Duration;
import java.util.Map;

@ApplicationScoped
public class MvelPluginExecutor implements PluginExecutor {

    static {
        System.setProperty("mvel3.compiler.lambda.persistence", "false");
    }

    private final PlaybookStore store;
    private final Cache<PluginIdentity, Evaluator<Map<String, Object>, Void, Object>> cache;

    @Inject
    public MvelPluginExecutor(PlaybookStore store) {
        this.store = store;
        this.cache = Caffeine.newBuilder()
            .maximumSize(256)
            .expireAfterAccess(Duration.ofHours(1))
            .build();
    }

    @Override
    public boolean supports(PluginManifest manifest) {
        return manifest.content().mode() == ContentMode.STORED
            && "mvel".equals(manifest.content().format());
    }

    @Override
    public Object execute(PluginManifest manifest, Map<String, Object> params) {
        PluginIdentity identity = manifest.identity();

        String script = store.load(identity)
            .orElseThrow(() -> new IllegalStateException(
                "No script stored for playbook: " + identity.name() + ":" + identity.version()));

        Evaluator<Map<String, Object>, Void, Object> evaluator = cache.get(identity,
            id -> compile(script, params, identity));

        try {
            return evaluator.eval(params);
        } catch (Exception e) {
            throw new RuntimeException(
                "MVEL playbook execution failed: " + identity.name(), e);
        }
    }

    private Evaluator<Map<String, Object>, Void, Object> compile(
            String script, Map<String, Object> params, PluginIdentity identity) {
        try {
            Map<String, Type<?>> types = MVEL.getTypeMap(params);
            return MVEL.<Object>map(Declaration.from(types))
                .<Object>out(Object.class)
                .block(script)
                .compile();
        } catch (Throwable e) {
            throw new RuntimeException(
                "Failed to compile MVEL playbook: " + identity.name(), e);
        }
    }
}
