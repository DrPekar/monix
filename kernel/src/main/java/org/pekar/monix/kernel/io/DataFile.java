package org.pekar.monix.kernel.io;

public interface DataFile extends PagedFile
{
    int write(Page page);
    Page read(int offset, int pageSize);
}
