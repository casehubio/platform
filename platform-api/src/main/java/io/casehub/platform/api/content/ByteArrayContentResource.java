package io.casehub.platform.api.content;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

final class ByteArrayContentResource implements ContentResource {

    private final byte[] data;
    private final String mimeType;
    private Path materializedPath;

    ByteArrayContentResource(byte[] data, String mimeType) {
        this.data = Objects.requireNonNull(data, "data");
        this.mimeType = mimeType;
    }

    @Override
    public InputStream openStream() {
        return new ByteArrayInputStream(data);
    }

    @Override
    public byte[] toBytes() {
        return data.clone();
    }

    @Override
    public synchronized Path materialize() throws IOException {
        if (materializedPath == null) {
            String suffix = SuffixUtil.suffixFromMimeType(mimeType);
            materializedPath = Files.createTempFile("content-", suffix);
            Files.write(materializedPath, data);
        }
        return materializedPath;
    }

    @Override
    public long size() {
        return data.length;
    }

    @Override
    public String mimeType() {
        return mimeType;
    }

    @Override
    public synchronized void close() throws IOException {
        if (materializedPath != null) {
            Files.deleteIfExists(materializedPath);
            materializedPath = null;
        }
    }
}
