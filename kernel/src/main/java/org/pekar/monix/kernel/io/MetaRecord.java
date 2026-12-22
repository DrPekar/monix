package org.pekar.monix.kernel.io;

import java.nio.ByteBuffer;
import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Record containing the metadata of a record
 */
public class MetaRecord
{
    private final int id;
    private final Map<String, String> metadata;
    private final Map<String, Integer> keyIndex = new HashMap<>();
    private ByteBuffer bytes;
    private int currentSize = INCREASE_SIZE - (Integer.SIZE / 8), endIndex = Integer.SIZE / 8;
    private static final int INCREASE_SIZE = 512;

    public MetaRecord(int id)
    {
        this.id = id;
        this.metadata = new HashMap<>();
        this.bytes = ByteBuffer.allocate(INCREASE_SIZE);
        this.bytes.putInt(id);
        this.bytes.rewind();
    }

    public static MetaRecord fromBytes(byte[] metaData)
    {
        ByteBuffer buffer = ByteBuffer.wrap(metaData);
        int id  = buffer.getInt();
        MetaRecord record = new MetaRecord(id);
        int bufferLimit = buffer.limit();
        StringBuilder keyBuilder = new StringBuilder(), valueBuilder = new StringBuilder();
        boolean readingKey = true;

        while (buffer.position() < bufferLimit)
        {
            byte b = buffer.get();

            if (b == ':')
            {
                readingKey = false;
                buffer.position(buffer.position() + 2);
            }

            else if (b == ';')
            {
                readingKey = true;

                String key = keyBuilder.toString(), value = valueBuilder.toString();
                byte[] valueBytes = value.getBytes();
                Stream<Byte> valueStream = IntStream.range(0, valueBytes.length).mapToObj(i -> valueBytes[i]).toList().stream();

                if (!valueStream.allMatch(val -> val < 0))  // TODO: Deleted bytes are in practice negative and not -1. Why when we explicitly set bytes of deleted values to -1?
                {
                    record.addMeta(key, value);
                }

                keyBuilder = new StringBuilder();
                valueBuilder = new StringBuilder();
                buffer.position(buffer.position() + 2);
            }

            else if (readingKey)
            {
                keyBuilder.append((char) b);
            }

            else
            {
                valueBuilder.append((char) b);
            }
        }

        return record;
    }

    public byte[] getMetaBytes()
    {
        int limit = this.bytes.limit();
        byte[] bytes = new byte[limit];
        this.bytes.get(bytes);
        this.bytes.rewind();

        for (int i = this.endIndex; i < limit; i++)
        {
            bytes[i] = -1;
        }

        return bytes;
    }

    public int getId()
    {
        return this.id;
    }

    public void addMeta(String key, String value)
    {
        if (this.metadata.containsKey(key))
        {
            throw new IllegalArgumentException("Metadata key '" + key + "' already exists for record ID " + this.id);
        }

        byte[] keyBytes = key.getBytes(), valueBytes = value.getBytes();
        int separatorSize = 6, recordSize = keyBytes.length + valueBytes.length + separatorSize;
        this.metadata.put(key, value);

        while (this.endIndex + recordSize > this.currentSize)
        {
            ByteBuffer bufferCopy = ByteBuffer.allocate(this.currentSize + INCREASE_SIZE);
            bufferCopy.put(this.bytes);
            this.bytes = bufferCopy;
            this.currentSize += INCREASE_SIZE;
            this.bytes.rewind();
        }

        this.bytes.position(this.endIndex);
        this.bytes.put(keyBytes);
        this.bytes.put(":::".getBytes());
        this.bytes.put(valueBytes);
        this.bytes.put(";;;".getBytes());
        this.keyIndex.put(key, this.endIndex);
        this.endIndex += recordSize;
        this.bytes.rewind();
    }

    public void removeMeta(String key)
    {
        if (!this.metadata.containsKey(key))
        {
            throw new IllegalArgumentException("Metadata key '" + key + "' does not exist for record ID " + this.id);
        }

        String value = this.metadata.get(key);
        this.metadata.remove(key);
        int keyIndex = this.keyIndex.get(key), valueStart = keyIndex + key.length() + 3;
        byte[] deletedValue = new byte[value.length()];
        Arrays.fill(deletedValue, (byte) -1);
        this.bytes.put(valueStart, deletedValue);
        this.bytes.rewind();
    }

    public Map<String, String> getMeta()
    {
        return this.metadata;
    }

    public int size()
    {
        return this.endIndex;
    }

    public MetaRecord split(int splitSize)
    {
        MetaRecord newRecord = new MetaRecord(this.id);
        boolean shouldMove = false;
        int currentSize = 0;
        Set<Map.Entry<String, String>> metaEntries = new HashSet<>(this.metadata.entrySet());

        for (Map.Entry<String, String> metaRecord : metaEntries)
        {
            int recordSize = metaRecord.getKey().length() + metaRecord.getValue().length() + 6;

            if (currentSize + recordSize > splitSize)
            {
                shouldMove = true;
            }

            if (shouldMove)
            {
                newRecord.addMeta(metaRecord.getKey(), metaRecord.getValue());
                removeMeta(metaRecord.getKey());
            }

            currentSize += recordSize;
        }

        return newRecord;
    }
}
