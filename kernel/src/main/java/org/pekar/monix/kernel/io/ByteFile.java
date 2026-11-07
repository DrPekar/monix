package org.pekar.monix.kernel.io;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

public class ByteFile implements File
{
    public enum FileMode
    {
        READ("r"), READ_WRITE("rw");

        private final String mode;

        FileMode(String mode)
        {
            this.mode = mode;
        }

        @Override
        public String toString()
        {
            return this.mode;
        }
    }

    private final RandomAccessFile file;
    private final FileMode mode;

    public ByteFile(String filename, FileMode mode)
    {
        try
        {
            this.file = new RandomAccessFile(filename, mode.toString());
            this.mode = mode;
        }

        catch (IOException e)
        {
            throw new RuntimeException("Failed to open '" + filename + "' in mode " + mode, e);
        }
    }

    public FileChannel channel()
    {
        return this.file.getChannel();
    }

    /**
     * Reads bytes into the byte buffer at a given offset
     * @param buffer Buffer to be filled with bytes
     * @param offset Offset within the file to read from
     * @return Number of read bytes
     */
    @Override
    public int read(ByteBuffer buffer, int offset)
    {
        // TODO: Do appropriate safety checks on the buffer and offset
        if (this.mode != FileMode.READ_WRITE)
        {
            throw new IllegalStateException("Byte file is read-only");
        }

        try
        {
            return channel().read(buffer, offset);
        }

        catch (IOException e)
        {
            throw new RuntimeException("Failed reading bytes from byte file", e);
        }
    }

    /**
     * Writes bytes in ByteBuffer to random access file via its file channel
     * @param buffer Contains bytes to be written
     * @param offset Position within the file to write bytes
     * @return Number of bytes written
     */
    @Override
    public int write(ByteBuffer buffer, int offset)
    {
        // TODO: Do appropriate safety checks on the buffer and offset
        try
        {
            return channel().write(buffer, offset);
        }

        catch (IOException e)
        {
            throw new RuntimeException("Failed writing bytes to byte file", e);
        }
    }

    @Override
    public void close()
    {
        try
        {
            this.file.close();
        }

        catch (IOException e)
        {
            throw new RuntimeException("Failed to close Random-Access-File '" + this.file + "'", e);
        }
    }
}
