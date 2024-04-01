package Shared;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class FileHandler {

    /**
     * Given a file name, chunk it up into packets and stick the packets in a HashMap with their block numbers as the keys.
     * @param maxDataSize Max size of the data to be stored in the packet.
     * @param fileName Name of the file to retrieve.
     * @return A HashMap of the file divided into packets.  Block numbers are the keys
     * @throws IOException
     */
    public static HashMap<Integer, TFTPPacketry.DataPacket> fileToHashmap(int maxDataSize, String fileName) throws IOException, FileNotFoundException {
        //TODO: Remove the tmp part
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

    public static void processReceivedData(HashMap<Integer, byte[]> blockByteMap, String filename) throws IOException {
        String savedName = "/tmp/received-" + filename;
        File receivedFile = new File(savedName);

        if(receivedFile.exists()) {
            //System.out.println("Deleting file");
            receivedFile.delete();
        }
        receivedFile.createNewFile();

        try(FileOutputStream outputStream = new FileOutputStream(receivedFile, true)) {
            for (Map.Entry<Integer, byte[]> entry : blockByteMap.entrySet()) {
                byte[] packet = entry.getValue();
                byte[] decodedBytes = XorHandler.encodeDecodeBytes(packet);
                outputStream.write(decodedBytes);
            }
        }
        System.out.println("Result saved to " + savedName);
        System.out.println("File size: " + receivedFile.length() + " bytes");
    }
}
