package io.casehub.platform.api.content;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

public interface ContentResource extends Closeable {

    InputStream openStream() throws IOException;

    byte[] toBytes() throws IOException;

    Path materialize() throws IOException;

    long size();

    String mimeType();

    static ContentResource of(byte[] data, String mimeType) {
        return new ByteArrayContentResource(data, mimeType);
    }

    static ContentResource of(Path file, String mimeType) {
        return new PathContentResource(file, mimeType);
    }

    static ContentResource of(Path file, String mimeType, boolean deleteOnClose) {
        return new PathContentResource(file, mimeType, deleteOnClose);
    }
}
