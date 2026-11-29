package org.pekar.monix.kernel.io;

import java.nio.ByteBuffer;
import java.util.List;

public interface Page
{
    int capacity();
    int available();
    int getSize();
    int getOffset();
    int write(Record record);
    List<Record> readAll();
    Record read(int index);
    boolean delete(int index);
    void clear();
    void flush();
    ByteBuffer bytes();
}
