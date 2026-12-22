package org.pekar.monix.kernel.io;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class MetaRecordTest
{
    @Test
    public void testGetId()
    {
        MetaRecord record = new MetaRecord(10);
        assertEquals(10, record.getId());
    }

    @Test
    public void testAddGetMeta()
    {
        MetaRecord record = new MetaRecord(10);
        record.addMeta("key1", "value1");
        record.addMeta("key2", "value2");
        record.addMeta("key3", "value3");

        Map<String, String> meta = record.getMeta();
        assertEquals(3, meta.size());
        assertTrue(meta.containsKey("key1"));
        assertTrue(meta.containsKey("key2"));
        assertTrue(meta.containsKey("key3"));
        assertEquals("value1", meta.get("key1"));
        assertEquals("value2", meta.get("key2"));
        assertEquals("value3", meta.get("key3"));
    }

    @Test
    public void testGetMetaBytes()
    {
        MetaRecord record = new MetaRecord(10);
        record.addMeta("key1", "value1");
        record.addMeta("key2", "value2");
        record.addMeta("key3", "value3");

        byte[] bytes = record.getMetaBytes();
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        buffer.rewind();
        assertEquals(512, bytes.length);

        int id = buffer.getInt();
        assertEquals(10, id);

        byte[] key1Bytes = new byte[4];
        buffer.get(key1Bytes);
        assertEquals("key1", new String(key1Bytes));
        buffer.position(buffer.position() + 3);

        byte[] value1Bytes = new byte[6];
        buffer.get(value1Bytes);
        assertEquals("value1", new String(value1Bytes));
        buffer.position(buffer.position() + 3);

        byte[] key2Bytes = new byte[4];
        buffer.get(key2Bytes);
        assertEquals("key2", new String(key2Bytes));
        buffer.position(buffer.position() + 3);

        byte[] value2Bytes = new byte[6];
        buffer.get(value2Bytes);
        assertEquals("value2", new String(value2Bytes));
        buffer.position(buffer.position() + 3);

        byte[] key3Bytes = new byte[4];
        buffer.get(key3Bytes);
        assertEquals("key3", new String(key3Bytes));
        buffer.position(buffer.position() + 3);

        byte[] value3Bytes = new byte[6];
        buffer.get(value3Bytes);
        assertEquals("value3", new String(value3Bytes));
        buffer.position(buffer.position() + 3);

        assertEquals(-1, buffer.getInt());   // Check that the next values are -1 as padding
    }

    @Test
    public void testGetMetaBytesIncrease()
    {
        MetaRecord record = new MetaRecord(10);
        int entries = 1000; // Should be enough for the internal byte buffer to be increased at least once

        for (int i = 1; i <= entries; i++)
        {
            record.addMeta("key" + i, "value" + i);
        }

        Map<String, String> meta = record.getMeta();
        assertEquals(1000, meta.size());

        for (int i = 1; i <= entries; i++)
        {
            assertEquals("value" + i, meta.get("key" + i));
        }
    }

    @Test
    public void testGetLarge()
    {
        MetaRecord record = new MetaRecord(10);
        int entries = 1000;

        for (int i = 1; i <= entries; i++)
        {
            record.addMeta("key" + i, "value" + i);
        }

        byte[] bytes = record.getMetaBytes();
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        buffer.rewind();

        int id = buffer.getInt();
        assertEquals(10, id);

        for (int i = 1; i <= entries; i++)
        {
            String expectedKey = "key" + i, expectedValue = "value" + i;
            byte[] keyBytes = new byte[expectedKey.length()], valueBytes = new byte[expectedValue.length()];
            buffer.get(keyBytes);
            buffer.position(buffer.position() + 3);
            buffer.get(valueBytes);
            buffer.position(buffer.position() + 3);
            assertEquals(expectedKey, new String(keyBytes));
            assertEquals(expectedValue, new String(valueBytes));
        }
    }

    @Test
    public void testRemoveMeta()
    {
        MetaRecord record = new MetaRecord(10);
        record.addMeta("key1", "value1");
        record.addMeta("key2", "value2");
        record.addMeta("key3", "value3");
        record.removeMeta("key2");

        Map<String, String> meta = record.getMeta();
        assertEquals(2, meta.size());
        assertEquals("value1", meta.get("key1"));
        assertEquals("value3", meta.get("key3"));

        byte[] bytes = record.getMetaBytes();
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        buffer.rewind();
        assertEquals(512, bytes.length);
        assertEquals(10, buffer.getInt());

        byte[] keyBytes = new byte[4], valueBytes = new byte[6];
        buffer.get(keyBytes);
        buffer.position(buffer.position() + 3);
        buffer.get(valueBytes);
        buffer.position(buffer.position() + 3);
        assertEquals("key1", new String(keyBytes));
        assertEquals("value1", new String(valueBytes));

        keyBytes = new byte[4];
        valueBytes = new byte[6];
        buffer.get(keyBytes);
        buffer.position(buffer.position() + 3);
        buffer.get(valueBytes);
        buffer.position(buffer.position() + 3);
        assertEquals("key2", new String(keyBytes));

        for (byte b : valueBytes)
        {
            assertEquals((byte) -1, b);
        }

        keyBytes = new byte[4];
        valueBytes = new byte[6];
        buffer.get(keyBytes);
        buffer.position(buffer.position() + 3);
        buffer.get(valueBytes);
        buffer.position(buffer.position() + 3);
        assertEquals("key3", new String(keyBytes));
        assertEquals("value3", new String(valueBytes));
    }

    @Test
    public void testFromBytes()
    {
        MetaRecord record = new MetaRecord(10);
        record.addMeta("key1", "value1");
        record.addMeta("key2", "value2");
        record.addMeta("key3", "value3");

        MetaRecord readRecord = MetaRecord.fromBytes(record.getMetaBytes());
        Map<String, String> meta = readRecord.getMeta();
        assertEquals(3, meta.size());
        assertEquals("value1", meta.get("key1"));
        assertEquals("value2", meta.get("key2"));
        assertEquals("value3", meta.get("key3"));

        record.removeMeta("key1");
        readRecord = MetaRecord.fromBytes(record.getMetaBytes());
        meta = readRecord.getMeta();
        assertEquals(2, meta.size());
        assertEquals("value2", meta.get("key2"));
        assertEquals("value3", meta.get("key3"));
    }

    @Test
    public void testSize()
    {
        MetaRecord record = new MetaRecord(10);
        record.addMeta("key1", "value1");
        record.addMeta("key2", "value2");
        record.addMeta("key3", "value3");
        assertEquals(52, record.size());
    }

    @Test
    public void testSplit()
    {
        MetaRecord record = new MetaRecord(10);
        record.addMeta("key1", "value1");
        record.addMeta("key2", "value2");
        record.addMeta("key3", "value3");
        record.addMeta("key4", "value4");
        record.addMeta("key5", "value5");
        record.addMeta("key6", "value6");
        record.addMeta("key7", "value7");
        record.addMeta("key8", "value8");
        record.addMeta("key9", "value9");

        MetaRecord newRecord = record.split(56);
        assertEquals(148, record.size());
        assertEquals(100, newRecord.size());
    }
}
