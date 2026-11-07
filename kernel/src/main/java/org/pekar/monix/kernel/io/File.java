package org.pekar.monix.kernel.io;

import java.io.Closeable;import java.nio.ByteBuffer;

public interface File extends Closeable
{
    int read(ByteBuffer buffer, int offset);
    int write(ByteBuffer buffer, int offset);
}
