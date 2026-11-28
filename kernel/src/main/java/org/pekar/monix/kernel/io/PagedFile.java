package org.pekar.monix.kernel.io;

import java.io.Closeable;

public interface PagedFile extends Closeable
{
    File getFile();
}
