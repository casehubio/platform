package io.casehub.platform.api.content;

final class SuffixUtil {

    private SuffixUtil() {}

    static String suffixFromMimeType(String mimeType) {
        if (mimeType == null) return ".bin";
        return switch (mimeType) {
            case "video/mp4" -> ".mp4";
            case "video/webm" -> ".webm";
            case "video/x-matroska" -> ".mkv";
            case "audio/mpeg" -> ".mp3";
            case "audio/ogg" -> ".ogg";
            case "audio/mp4" -> ".m4a";
            case "audio/wav", "audio/x-wav" -> ".wav";
            case "audio/flac" -> ".flac";
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            case "application/json" -> ".json";
            case "text/plain" -> ".txt";
            case "text/html" -> ".html";
            case "text/xml", "application/xml" -> ".xml";
            default -> {
                int slash = mimeType.indexOf('/');
                if (slash >= 0 && slash < mimeType.length() - 1) {
                    String sub = mimeType.substring(slash + 1);
                    if (sub.matches("[a-z0-9]+")) {
                        yield "." + sub;
                    }
                }
                yield ".bin";
            }
        };
    }
}
