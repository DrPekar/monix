package org.pekar.monix.kernel.io;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class RecordPageTest
{
    private DataFile file;
    private RecordPage page;
    private static final int RECORD_SIZE = (3 * Integer.SIZE / 8) + 3;

    @BeforeEach
    public void setup()
    {
        this.file = new RecordFile("test.data", ByteFile.FileMode.READ_WRITE);
        this.page = new RecordPage(this.file, 0, 1024, RECORD_SIZE);
    }

    @AfterEach
    public void tearDown() throws IOException
    {
        this.file.close();
        new File("test.data").delete();
    }

    @Test
    public void testWrite()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{7, 8, 9});
        assertEquals(0, this.page.write(r1));
        assertEquals(1, this.page.write(r2));
        assertEquals(2, this.page.write(r3));
    }

    @Test
    public void testWriteOverflow()
    {
        final int allowedInsertions = this.page.available();

        for (int i = 0; i < allowedInsertions; i++)
        {
            Record r = new Record(i, new byte[]{1, 1, 1});
            this.page.write(r);
        }

        Record illegalRecord = new Record(68, new byte[]{1, 1, 1});
        assertThrows(IllegalStateException.class, () -> this.page.write(illegalRecord));
    }

    @Test
    public void testCapacity()
    {
        assertEquals(1024, this.page.capacity());
    }

    @Test
    public void testOffset()
    {
        assertEquals(0, this.page.getOffset());
    }

    @Test
    public void testRead()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{7, 8, 9});
        this.page.write(r1);
        this.page.write(r2);
        this.page.write(r3);
        assertEquals(r1, this.page.read(0));
        assertEquals(r2, this.page.read(1));
        assertEquals(r3, this.page.read(2));
    }

    @Test
    public void testReadAll()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{7, 8, 9});
        this.page.write(r1);
        this.page.write(r2);
        this.page.write(r3);
        assertEquals(List.of(r1, r2, r3), this.page.readAll());
    }

    @Test
    public void testDelete()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{7, 8, 9}), r4 = new Record(4, new byte[]{10, 11, 12}),
                r5 = new Record(5, new byte[]{13, 14, 15});
        this.page.write(r1);
        this.page.write(r2);
        this.page.write(r3);
        this.page.write(r4);
        this.page.write(r5);
        assertTrue(this.page.delete(2));
        assertTrue(this.page.delete(4));
        assertFalse(this.page.delete(2));
        assertFalse(this.page.delete(5));
        assertEquals(List.of(r1, r2, r4), this.page.readAll());
    }

    @Test
    public void testClear()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{7, 8, 9}), r4 = new Record(4, new byte[]{10, 11, 12}),
                r5 = new Record(5, new byte[]{13, 14, 15});
        int available = this.page.available();
        this.page.write(r1);
        this.page.write(r2);
        this.page.write(r3);
        this.page.write(r4);
        this.page.write(r5);
        assertEquals(available - 5, this.page.available());

        this.page.clear();
        assertEquals(available, this.page.available());
    }

    @Test
    public void testFlush()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{7, 8, 9}), r4 = new Record(4, new byte[]{10, 11, 12}),
                r5 = new Record(5, new byte[]{13, 14, 15});
        this.page.write(r1);
        this.page.write(r2);
        this.page.write(r3);
        this.page.write(r4);
        this.page.write(r5);
        this.page.delete(2);
        this.page.flush();

        ByteBuffer buffer = ByteBuffer.allocate(1024);
        this.file.getFile().read(buffer, 0);
        buffer.rewind();

        RecordPage readPage = new RecordPage(this.file, buffer, 0, 1024);
        assertEquals(List.of(r1, r2, r4, r5), readPage.readAll());
    }
}
