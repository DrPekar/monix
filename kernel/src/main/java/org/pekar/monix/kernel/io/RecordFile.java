package org.pekar.monix.kernel.io;

import java.io.IOException;
import java.nio.ByteBuffer;

public class RecordFile implements DataFile
{
    private final String filename;
    private final File file;

    public RecordFile(String filename, ByteFile.FileMode mode)
    {
        this.filename = filename;
        this.file = new ByteFile(filename, mode);
    }

    /**
     * Getter to file name of ByteFile
     * @return ByteFile file name
     */
    public String filename()
    {
        return this.filename;
    }

    @Override
    public File getFile()
    {
        return this.file;
    }

    /**
     * Writes page to the page offset with override privileges
     * @param page Page to be written
     * @return Offset of written page
     */
    @Override
    public int write(Page page)
    {
        int offset = page.getOffset();

        if (offset % page.getSize() != 0)
        {
            throw new IllegalStateException("Page is not aligned with page size");
        }

        this.file.write(page.bytes(), offset);
        return offset;
    }

    /**
     * Reads a page from a given offset
     * @param offset Position within the file where the page data starts
     * @param pageSize Size of page to be read
     * @return Read page
     */
    @Override
    public Page read(int offset, int pageSize)
    {
        if (offset < 0)
        {
            throw new IllegalArgumentException("Offset is negative");
        }

        else if (pageSize <= 0)
        {
            throw new IllegalArgumentException("Page size (" + pageSize + ") is invalid");
        }

        ByteBuffer buffer = ByteBuffer.allocate(pageSize);
        int read = this.file.read(buffer, offset);

        if (read != pageSize)
        {
            throw new RuntimeException("Page size and read size mis-match");
        }

        return new RecordPage(this, buffer, offset, pageSize);
    }

    @Override
    public void close() throws IOException
    {
        this.file.close();
    }
}
