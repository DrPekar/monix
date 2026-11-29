package org.pekar.monix.kernel.io;

import java.lang.reflect.Array;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public abstract class BasePage
{
    public enum Mode { READ_WRITE, CREATE }

    protected final int pageSize, offset;
    protected int count = 0, recordSize = 0, recordCapacity, remainingSlots;
    protected final Mode mode;
    protected final DataFile file;
    protected List<Record> pageRecords;
    protected boolean hasSpotsLeft;
    protected final ByteBuffer header;    // Contains record size, number of records, byte capacity (including header)
    protected boolean[] occupancy;
    protected static final int HEADER_SIZE = 12;   // Size of three ints

    // Read-page constructor
    protected BasePage(DataFile file, ByteBuffer pageData, int offset, int size)
    {
        this.file = file;
        this.pageSize = size;
        this.offset = offset;
        this.mode = Mode.READ_WRITE;
        this.header = ByteBuffer.allocateDirect(HEADER_SIZE);
        readInitPage(pageData);
    }

    // Empty page constructor
    protected BasePage(DataFile file, int offset, int size, int recordSize)
    {
        if (size < 0)
        {
            throw new IllegalArgumentException("Page size cannot be negative");
        }

        else if (size % 8 != 0)
        {
            throw new IllegalArgumentException("Page size must be divisible by 8");
        }

        else if (size - HEADER_SIZE < recordSize)
        {
            throw new IllegalArgumentException("Size not large enough to fit a single record");
        }

        this.file = file;
        this.pageSize = size;
        this.offset = offset;
        this.recordSize = recordSize;
        this.recordCapacity = (size - HEADER_SIZE) / recordSize;    // We want the floored value
        this.mode = Mode.CREATE;
        this.pageRecords = new ArrayList<>(this.recordCapacity);
        this.header = ByteBuffer.allocateDirect(HEADER_SIZE);
        this.remainingSlots = this.recordCapacity;
        this.occupancy = new boolean[this.recordCapacity];
        emptyInitPage();
    }

    private void readInitPage(ByteBuffer pageBuffer)
    {
        int recordSize = pageBuffer.getInt(), recordCount = pageBuffer.getInt(), pageSize = pageBuffer.getInt();
        int currentRead = pageBuffer.position(), index = 0;

        if (pageSize != this.pageSize)
        {
            throw new IllegalStateException("Read page size (" + pageSize + ") does not match initialized page size (" + this.pageSize + ")");
        }

        this.count = recordCount;
        this.recordSize = recordSize;
        this.recordCapacity = (this.pageSize - HEADER_SIZE) / this.recordSize;
        this.pageRecords = new ArrayList<>(this.recordCapacity);
        this.header.putInt(this.recordSize);
        this.header.putInt(recordCount);
        this.header.putInt(this.pageSize);
        this.hasSpotsLeft = this.count < this.recordCapacity;
        this.occupancy = new boolean[this.recordCapacity];
        this.remainingSlots = this.recordCapacity - this.count;

        while (currentRead + recordSize <= this.pageSize)
        {
            byte[] recordData = new byte[recordSize];
            Record record = null;
            boolean isNullRecord = true;
            pageBuffer.get(currentRead, recordData);

            for (byte b : recordData)
            {
                if (b != -1)
                {
                    isNullRecord = false;
                    break;
                }
            }

            if (!isNullRecord)
            {
                record = Record.fromBytes(recordData);
            }

            this.pageRecords.add(record);
            this.occupancy[index++] = record != null;
            currentRead += recordSize;
        }
    }

    private void emptyInitPage()
    {
        this.header.putInt(this.recordSize);
        this.header.putInt(0);  // Represents record count
        this.header.putInt(this.pageSize);
        this.pageRecords.addAll(Collections.nCopies(this.recordCapacity, null));
        this.hasSpotsLeft = true;
        Arrays.fill(this.occupancy, false);
    }

    public int getOffset()
    {
        return this.offset;
    }

    public int getSize()
    {
        return this.pageSize;
    }

    public ByteBuffer bytes()
    {
        byte[] nullRecord = new byte[this.recordSize];
        ByteBuffer buffer = ByteBuffer.allocateDirect(this.pageSize);   // All bytes are initialized to zero already
        this.header.rewind();
        buffer.put(this.header);
        Arrays.fill(nullRecord, (byte) -1);

        for (int i = 0; i < this.recordCapacity; i++)
        {
            Record record = this.pageRecords.get(i);

            if (record != null)
            {
                buffer.put(record.getBytes());
            }

            else
            {
                buffer.put(nullRecord);
            }
        }

        buffer.rewind();
        return buffer;
    }
}
