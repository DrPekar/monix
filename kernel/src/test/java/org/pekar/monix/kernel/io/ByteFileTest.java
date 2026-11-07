package org.pekar.monix.kernel.io;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.*;

public class ByteFileTest
{
    private ByteFile writeFile;

    @BeforeEach
    public void setup()
    {
        this.writeFile = new ByteFile("write_test.dat", ByteFile.FileMode.READ_WRITE);
    }

    @AfterEach
    public void tearDown()
    {
        this.writeFile.close();

        java.io.File deleteWriteFile = new java.io.File("write_test.dat");
        deleteWriteFile.delete();
    }

    @Test
    public void testWriteSimple()
    {
        String text = "ABCDEF";
        ByteBuffer buffer = ByteBuffer.wrap(text.getBytes());
        int written = this.writeFile.write(buffer, 0);
        assertEquals(text.length(), written);

        ByteBuffer readBuffer = ByteBuffer.allocate(text.length());
        int read = this.writeFile.read(readBuffer, 0);
        assertEquals(text.length(), read);
        readBuffer.rewind();

        byte[] readBytes = new byte[text.length()];
        readBuffer.get(readBytes);
        String readStr = new String(readBytes);
        assertEquals(text, readStr);
    }

    @Test
    public void testWriteSequence()
    {
        int intSize = Integer.SIZE / 8, doubleSize = Double.SIZE / 8;
        byte[] data = new byte[]{1, 2, 3, 4, 5};
        ByteBuffer buffer = ByteBuffer.allocate(intSize + doubleSize + data.length);
        buffer.putInt(1);
        buffer.putDouble(1.5);
        buffer.put(data);
        buffer.rewind();

        int written = this.writeFile.write(buffer, 0);
        assertEquals(intSize + doubleSize + data.length, written);

        buffer = ByteBuffer.allocate(intSize + doubleSize);
        buffer.putInt(2);
        buffer.putDouble(2.5);
        buffer.rewind();

        written = this.writeFile.write(buffer, intSize + doubleSize + data.length);
        assertEquals(intSize + doubleSize, written);

        ByteBuffer readBuffer1 = ByteBuffer.allocate(intSize + doubleSize + data.length);
        int read = this.writeFile.read(readBuffer1, 0);
        readBuffer1.rewind();
        assertEquals(intSize + doubleSize + data.length, read);
        assertEquals(1, readBuffer1.getInt());
        assertEquals(1.5, readBuffer1.getDouble());

        byte[] readData = new byte[data.length];
        readBuffer1.get(readData);
        assertEquals(data.length, readData.length);
        assertArrayEquals(data, readData);

        ByteBuffer readBuffer2 = ByteBuffer.allocate(intSize + doubleSize);
        read = this.writeFile.read(readBuffer2, intSize + doubleSize + data.length);
        readBuffer2.rewind();
        assertEquals(intSize + doubleSize, read);
        assertEquals(2, readBuffer2.getInt());
        assertEquals(2.5, readBuffer2.getDouble());
    }

    @Test
    public void readSectionConcurrent() throws InterruptedException
    {
        byte[] data1 = new byte[]{1, 2, 3, 4, 5}, data2 = new byte[]{6, 7, 8, 9, 10},
                data3 = new byte[]{11, 12, 13, 14, 15}, data4 = new byte[]{16, 17, 18, 19, 20};
        int size = data1.length + data2.length + data3.length + data4.length;
        ByteBuffer buffer = ByteBuffer.allocate(size);
        buffer.put(data1);
        buffer.put(data2);
        buffer.put(data3);
        buffer.put(data4);
        buffer.rewind();

        int written = this.writeFile.write(buffer, 0);
        assertEquals(size, written);

        ByteBuffer buffer1 = ByteBuffer.allocate(data1.length), buffer2 = ByteBuffer.allocate(data2.length),
                buffer3 = ByteBuffer.allocate(data3.length), buffer4 = ByteBuffer.allocate(data4.length);
        Thread thread1 = new Thread(() -> this.writeFile.read(buffer1, 0)),
                thread2 = new Thread(() -> this.writeFile.read(buffer2, data1.length)),
                thread3 = new Thread(() -> this.writeFile.read(buffer3, data1.length + data2.length)),
                thread4 = new Thread(() -> this.writeFile.read(buffer4, data1.length + data2.length + data3.length));
        thread1.start();
        thread2.start();
        thread3.start();
        thread4.start();
        thread1.join();
        thread2.join();
        thread3.join();
        thread4.join();
        buffer1.rewind();
        buffer2.rewind();
        buffer3.rewind();
        buffer4.rewind();

        byte[] readData1 = new byte[data1.length], readData2 = new byte[data2.length],
                readData3 = new byte[data3.length], readData4 = new byte[data4.length];
        buffer1.get(readData1);
        buffer2.get(readData2);
        buffer3.get(readData3);
        buffer4.get(readData4);
        assertArrayEquals(data1, readData1);
        assertArrayEquals(data2, readData2);
        assertArrayEquals(data3, readData3);
        assertArrayEquals(data4, readData4);
    }

    @Test
    public void readAllConcurrent() throws InterruptedException
    {
        byte[] data1 = new byte[]{1, 2, 3, 4, 5}, data2 = new byte[]{6, 7, 8, 9, 10},
                data3 = new byte[]{11, 12, 13, 14, 15}, data4 = new byte[]{16, 17, 18, 19, 20};
        byte[] allData = new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20};
        int size = data1.length + data2.length + data3.length + data4.length;
        ByteBuffer buffer = ByteBuffer.allocate(size);
        buffer.put(data1);
        buffer.put(data2);
        buffer.put(data3);
        buffer.put(data4);
        buffer.rewind();

        int written = this.writeFile.write(buffer, 0);
        assertEquals(size, written);

        ByteBuffer buffer1 = ByteBuffer.allocate(size), buffer2 = ByteBuffer.allocate(size),
                buffer3 = ByteBuffer.allocate(size), buffer4 = ByteBuffer.allocate(size);
        Thread thread1 = new Thread(() -> this.writeFile.read(buffer1, 0)),
                thread2 = new Thread(() -> this.writeFile.read(buffer2, 0)),
                thread3 = new Thread(() -> this.writeFile.read(buffer3, 0)),
                thread4 = new Thread(() -> this.writeFile.read(buffer4, 0));
        thread1.start();
        thread2.start();
        thread3.start();
        thread4.start();
        thread1.join();
        thread2.join();
        thread3.join();
        thread4.join();
        buffer1.rewind();
        buffer2.rewind();
        buffer3.rewind();
        buffer4.rewind();

        byte[] readData1 = new byte[size], readData2 = new byte[size],
                readData3 = new byte[size], readData4 = new byte[size];
        buffer1.get(readData1);
        buffer2.get(readData2);
        buffer3.get(readData3);
        buffer4.get(readData4);
        assertArrayEquals(allData, readData1);
        assertArrayEquals(allData, readData2);
        assertArrayEquals(allData, readData3);
        assertArrayEquals(allData, readData4);
    }
}
