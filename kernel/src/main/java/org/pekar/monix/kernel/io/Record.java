package org.pekar.monix.kernel.io;

import java.nio.ByteBuffer;

/**
 * Read-only object stored on disk
 */
public class Record
{
    private final int id, dataSize, dataOffset;
    private final ByteBuffer bytes;
    private static final int INT_SIZE = Integer.SIZE / 8;

    public Record(int id, byte[] data)
    {
        if (data == null || data.length == 0)
        {
            throw new IllegalArgumentException("Data cannot be null or empty");
        }

        int headerCapacity = INT_SIZE * 3;
        this.id = id;
        this.dataSize = data.length;
        this.dataOffset = headerCapacity;

        ByteBuffer buffer = ByteBuffer.allocate(headerCapacity + this.dataSize);
        buffer.putInt(this.id);
        buffer.putInt(this.dataOffset);
        buffer.putInt(this.dataSize);
        buffer.put(this.dataOffset, data);
        buffer.rewind();

        this.bytes = buffer.asReadOnlyBuffer();
    }

    /**
     * Deserializes a byte array into a Record instance
     * @param recordData Serializes Record instance
     * @return Deserialized bytes into Record instance
     */
    public static Record fromBytes(byte[] recordData)
    {
        ByteBuffer buffer = ByteBuffer.wrap(recordData);
        int id = buffer.getInt(), offset = buffer.getInt(), dataSize = buffer.getInt();
        byte[] data = new byte[dataSize];
        buffer.get(offset, data);

        return new Record(id, data);
    }

    public ByteBuffer getBytes()
    {
        this.bytes.rewind();
        return this.bytes;
    }

    public int getId()
    {
        return this.id;
    }

    public int getSize()
    {
        return this.dataSize + this.dataOffset;
    }

    public int getDataSize()
    {
        return this.dataSize;
    }

    public byte[] getData()
    {
        byte[] bytes = new byte[this.dataSize];
        this.bytes.get(this.dataOffset, bytes);
        this.bytes.rewind();

        return bytes;
    }

    @Override
    public boolean equals(Object o)
    {
        if (o == this)
        {
            return true;
        }

        else if (!(o instanceof Record))
        {
            return false;
        }

        Record other = (Record) o;

        return this.id == other.id && this.dataSize == other.dataSize &&
                this.dataOffset == other.dataOffset;
    }
}
