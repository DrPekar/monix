package org.pekar.monix.kernel.io;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RecordFileTest
{
    private RecordFile records;
    private static final int RECORD_SIZE = (3 * Integer.SIZE / 8) + 3;

    @BeforeEach
    public void setup()
    {
        this.records = new RecordFile("test.data", ByteFile.FileMode.READ_WRITE);
    }

    @AfterEach
    public void tearDown() throws IOException
    {
        this.records.close();
    }

    @Test
    public void testFilename()
    {
        assertEquals("test.data", this.records.filename());
    }

    @Test
    public void testWrite()
    {
        Record r1 = new Record(1, new byte[]{1, 2, 3}), r2 = new Record(2, new byte[]{4, 5, 6}),
                r3 = new Record(3, new byte[]{0, 0, 0}), r4 = new Record(4, new byte[]{1, 1, 1}),
                r5 = new Record(5, new byte[]{2, 2, 2}), r6 = new Record(6, new byte[]{3, 3, 3});
        Page p1 = new RecordPage(this.records, 0, 1024, RECORD_SIZE),
                p2 = new RecordPage(this.records, 1024, 1024, RECORD_SIZE);
        p1.write(r1);
        p1.write(r2);
        p1.write(r1);
        p2.write(r3);
        p2.write(r4);
        p2.write(r5);
        p2.write(r6);
        assertEquals(0, this.records.write(p1));
        assertEquals(1024, this.records.write(p2));

        ByteBuffer p1Buffer = ByteBuffer.allocate(1024), p2Buffer = ByteBuffer.allocate(1024);
        this.records.getFile().read(p1Buffer, 0);
        this.records.getFile().read(p2Buffer, 1024);
        p1Buffer.rewind();
        p2Buffer.rewind();

        Page p1Copy = new RecordPage(this.records, p1Buffer, 0, 1024);
        Page p2Copy = new RecordPage(this.records, p2Buffer, 1024, 1024);
        assertEquals(3, p1Copy.readAll().size());
        assertEquals(4, p2Copy.readAll().size());
        assertEquals(List.of(r1, r2, r1), p1Copy.readAll());
        assertEquals(List.of(r3, r4, r5, r6), p2Copy.readAll());
    }
}
