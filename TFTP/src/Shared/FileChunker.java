package Shared;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

public class FileChunker {

    /**
     * Given a file name, chunk it up into packets and stick the packets in a HashMap with their block numbers as the keys.
     * @param maxDataSize Max size of the data to be stored in the packet.
     * @param fileName Name of the file to retrieve.
     * @return A HashMap of the file divided into packets.  Block numbers are the keys
     * @throws IOException
     */
    public static HashMap<Integer, TFTPPacketry.DataPacket> fileToHashmap(int maxDataSize, String fileName) throws IOException, FileNotFoundException {
        //Load in our file
        File file = new File(fileName);
        FileInputStream fileStream = new FileInputStream(file);

        HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap = new HashMap<>();

        int block = 1;
        int numLastBytes = 0;

        while (fileStream.available() != 0) {
            TFTPPacketry.DataPacket packet;

            byte[] chunkBytes;
            if (fileStream.available() > maxDataSize) {
                chunkBytes = new byte[maxDataSize];
            } else {
                chunkBytes = new byte[fileStream.available()];
            }

            fileStream.read(chunkBytes);
            numLastBytes = chunkBytes.length;

            byte[] encodedBytes = XorHandler.encodeDecodeBytes(chunkBytes);
            packet = new TFTPPacketry.DataPacket(Codes.intToTwoBytes(block), encodedBytes);

            blockPacketMap.put(block, packet);
            block++;
        }

        if(numLastBytes == maxDataSize) {
            TFTPPacketry.DataPacket packet = new TFTPPacketry.DataPacket(Codes.intToTwoBytes(block), new byte[]{});
            blockPacketMap.put(block, packet);
        }

        fileStream.close();

        return blockPacketMap;
    }
}
