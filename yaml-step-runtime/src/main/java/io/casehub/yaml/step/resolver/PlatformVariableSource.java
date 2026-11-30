package io.casehub.yaml.step.resolver;

import io.casehub.yaml.plugin.api.DomainVariableSource;

import java.util.Locale;

public class PlatformVariableSource implements DomainVariableSource {

    private final String os;
    private final String arch;

    public PlatformVariableSource() {
        this.os = detectOs();
        this.arch = normalizeArch(System.getProperty("os.arch", "unknown"));
    }

    @Override
    public String prefix() {
        return "platform";
    }

    @Override
    public Object resolve(String path) {
        return switch (path) {
            case "os" -> os;
            case "arch" -> arch;
            default -> null;
        };
    }

    private static String detectOs() {
        String name = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (name.contains("mac") || name.contains("darwin")) return "macos";
        if (name.contains("linux")) return "linux";
        if (name.contains("windows")) return "windows";
        return name;
    }

    private static String normalizeArch(String arch) {
        return switch (arch.toLowerCase(Locale.ROOT)) {
            case "aarch64", "arm64" -> "aarch64";
            case "x86_64", "amd64" -> "x86_64";
            default -> arch;
        };
    }
}
