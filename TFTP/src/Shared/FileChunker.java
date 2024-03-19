package Shared;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

public class FileChunker {

    public static HashMap<Integer, TFTPPacketry.DataPacket> fileToHashmap(int maxDataSize, String fileName) throws IOException {
        //Load in our file
        File file = new File("/tmp/" + fileName);
        long fileSize = file.length();
        FileInputStream fileStream = new FileInputStream(file);

        HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap = new HashMap<>();

        int block = 1;
        TFTPPacketry.DataPacket packet;
        while (fileStream.available() != 0) {
            byte chunkBytes[];
            if (fileStream.available() > maxDataSize) {
                chunkBytes = new byte[maxDataSize];
            } else {
                chunkBytes = new byte[fileStream.available()];
            }

            fileStream.read(chunkBytes);
            packet = new TFTPPacketry.DataPacket(Codes.intToTwoBytes(block), chunkBytes);

            blockPacketMap.put(block, packet);
            block++;
        }

        return blockPacketMap;
    }
}
