package io.casehub.platform.api.content;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

final class PathContentResource implements ContentResource {

    private final Path file;
    private final String mimeType;
    private final boolean deleteOnClose;

    PathContentResource(Path file, String mimeType) {
        this(file, mimeType, false);
    }

    PathContentResource(Path file, String mimeType, boolean deleteOnClose) {
        this.file = Objects.requireNonNull(file, "file");
        this.mimeType = mimeType;
        this.deleteOnClose = deleteOnClose;
    }

    @Override
    public InputStream openStream() throws IOException {
        return Files.newInputStream(file);
    }

    @Override
    public byte[] toBytes() throws IOException {
        return Files.readAllBytes(file);
    }

    @Override
    public Path materialize() {
        return file;
    }

    @Override
    public long size() {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return -1;
        }
    }

    @Override
    public String mimeType() {
        return mimeType;
    }

    @Override
    public void close() throws IOException {
        if (deleteOnClose) {
            Files.deleteIfExists(file);
        }
    }
}
