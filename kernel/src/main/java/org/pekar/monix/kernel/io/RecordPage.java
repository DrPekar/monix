package org.pekar.monix.kernel.io;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Objects;

// TODO: Create bitmap containing positions of used and unused slots to to speed up lookup performance
// TODO: Maintain count of available slots left to be used in write()
public class RecordPage extends BasePage implements Page
{
    // Read page constructor
    public RecordPage(DataFile file, ByteBuffer pageData, int offset, int size)
    {
        super(file, pageData, offset, size);
    }

    // Create page constructor
    public RecordPage(DataFile file, int offset, int size, int recordSize)
    {
        super(file, offset, size, recordSize);
    }

    /**
     * Full capacity of the page
     * @return Page capacity in bytes (including header)
     */
    @Override
    public int capacity()
    {
        return super.pageSize;
    }

    /**
     * Number of available slots for records
     * @return Number of open slots for records
     */
    @Override
    public int available()
    {
        return super.recordCapacity - super.count;
    }

    /**
     * Offset within a data file that this page starts
     * @return Byte offset within data file from which this page starts
     */
    @Override
    public int getOffset()
    {
        return this.offset;
    }

    /**
     * Writes record to page and flushed immediately to the data file
     * @param record Record to add to the page
     * @return Record index of new written record
     */
    @Override
    public int write(Record record)
    {
        if (!this.hasSpotsLeft)
        {
            throw new IllegalStateException("Page is full");
        }

        if (super.recordSize == 0)
        {
            super.recordSize = record.getSize();
        }

        long spotsLeft = this.pageRecords.stream().filter(Objects::isNull).count();
        int insertionIndex = -1;

        for (int slot = 0; slot < this.recordCapacity; slot++)
        {
            if (this.pageRecords.get(slot) == null)
            {
                this.pageRecords.set(slot, record);
                insertionIndex = slot;
                break;
            }
        }

        if (spotsLeft <= 1)
        {
            this.hasSpotsLeft = false;
        }

        this.count++;
        this.header.putInt(4, this.count);

        return insertionIndex;
    }

    /**
     * Reads a record from the page
     * @param index Index within the page of the record to read
     * @return Record stored in the page or null if the page slot is unoccupied
     */
    @Override
    public Record read(int index)
    {
        if (index < 0 || index >= this.pageRecords.size())
        {
            throw new IndexOutOfBoundsException("Read index " + index + " is out of bounds in page");
        }

        return this.pageRecords.get(index);
    }

    /**
     * Reads all records in the page
     * @return ALl page records
     */
    @Override
    public List<Record> readAll()
    {
        return this.pageRecords.stream().filter(Objects::nonNull).toList();
    }

    /**
     * Deletes a single record from the page
     * @param index Index of the record withing the page to delete
     * @return Whether the deletion was successful
     */
    @Override
    public boolean delete(int index)
    {
        if (index < 0 || index >= this.pageRecords.size())
        {
            throw new IndexOutOfBoundsException("Delete index " + index + " is out of bounds in page");
        }

        else if (this.pageRecords.get(index) == null)
        {
            return false;
        }

        this.pageRecords.set(index, null);
        this.count--;
        this.hasSpotsLeft = true;
        this.header.putInt(4, this.count);

        return true;
    }

    /**
     * Clears a page
     */
    @Override
    public void clear()
    {
        for (int i = 0; i < this.recordCapacity; i++)
        {
            this.pageRecords.set(i, null);
        }

        this.count = 0;
        this.hasSpotsLeft = true;
        this.header.putInt(4, this.count);
        flush();
    }

    /**
     *
     */
    @Override
    public void flush()
    {
        super.file.write(this);
    }
}
