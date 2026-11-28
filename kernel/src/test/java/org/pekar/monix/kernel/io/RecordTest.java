package org.pekar.monix.kernel.io;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class RecordTest
{
    @Test
    public void testGetData()
    {
        Record record = new Record(1, new byte[]{1, 2, 3, 4, 5});
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5}, record.getData());

        record = new Record(2, "data".getBytes());
        assertEquals("data", new String(record.getData()));
    }

    @Test
    public void testGetId()
    {
        Record record = new Record(1, new byte[]{1, 2, 3, 4, 5});
        assertEquals(1, record.getId());
    }

    @Test
    public void testGetSize()
    {
        Record record = new Record(1, new byte[]{1, 2, 3, 4, 5});
        assertEquals((3 * Integer.SIZE / 8) + 5, record.getSize());
    }

    @Test
    public void getDataSize()
    {
        Record record = new Record(1, new byte[]{1, 2, 3, 4, 5});
        assertEquals(5, record.getDataSize());
    }

    @Test
    public void testGetBytes()
    {
        Record record = new Record(1, new byte[]{1, 2, 3, 4, 5});
        ByteBuffer buffer = record.getBytes();
        assertEquals(0, buffer.position());
        assertEquals(1, buffer.getInt());
        assertEquals(3 * Integer.SIZE / 8, buffer.getInt());
        assertEquals(5, buffer.getInt());
        assertEquals(5, buffer.remaining());
        assertEquals(1, buffer.get());
        assertEquals(2, buffer.get());
        assertEquals(3, buffer.get());
        assertEquals(4, buffer.get());
        assertEquals(5, buffer.get());
        assertEquals(0, buffer.remaining());
    }

    @Test
    public void testFromBytes()
    {
        Record record = new Record(1, new byte[]{1, 2, 3, 4, 5});
        byte[] recordBytes = new byte[(3 * Integer.SIZE / 8) + 5];
        record.getBytes().get(recordBytes, 0, recordBytes.length);

        Record deserializedRecord = Record.fromBytes(recordBytes);
        assertEquals(1, deserializedRecord.getId());
        assertEquals(5, deserializedRecord.getDataSize());
        assertEquals(deserializedRecord.getDataSize() + (3 * Integer.SIZE / 8), deserializedRecord.getSize());
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5}, deserializedRecord.getData());
    }
}
