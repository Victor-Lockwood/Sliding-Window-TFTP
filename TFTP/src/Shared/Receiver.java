package Shared;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.Selector;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class Receiver {

    public static void receive(int receiveWindowSize, DatagramChannel client, SocketAddress serverAddress, Selector selector) throws IOException, InterruptedException {
        HashMap<Integer, byte[]> blockByteMap = new HashMap<>();
        boolean finished = false;
        boolean dropOne = false;

        int largestAcceptableFrame = receiveWindowSize;
        int lastFrameReceived = 0;

        while(!finished) {
            ByteBuffer dataBuffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);
            selector.select();
            client.receive(dataBuffer);
            dataBuffer.flip();

            //TODO: Uncomment for drop simulation
            int luckyDrop = ThreadLocalRandom.current().nextInt(100);
            if(luckyDrop == 1)  {
                System.out.println("Dropping");
                Thread.sleep(15);
                continue;
            }

            byte[] opcodes = TFTPPacketry.getOpcode(dataBuffer);
            //TODO: Handle error codes appropriately
            if(!Arrays.equals(opcodes, Codes.OPCODE_DATA)) {
                continue;
            }

            TFTPPacketry.DataPacket dataPacket = TFTPPacketry.DataPacket.bytesToPacket(dataBuffer);
            int blockNumber = Codes.twoBytesToInt(dataPacket.blockNumber);

            if(blockNumber == 20 && !dropOne) {
                dropOne = true;
                Thread.sleep(20);
                continue;
            }

            System.out.println("Received block number " + blockNumber);
            if(!blockByteMap.containsKey(blockNumber)) {
                lastFrameReceived = blockNumber;
                blockByteMap.put(blockNumber, dataPacket.data);
                largestAcceptableFrame = lastFrameReceived + receiveWindowSize;
            } else {
                System.out.println("Duplicated packet, discarding.  Block #" + blockNumber);
            }

            if(dataPacket.data.length < Codes.MAX_DATA_SIZE) finished = true;

            TFTPPacketry.AckPacket dataAck = new TFTPPacketry.AckPacket(dataPacket.blockNumber);
            ByteBuffer dataAckBuffer = dataAck.packetToBytes();
            client.send(dataAckBuffer, serverAddress);
        }

        File receivedFile = new File("/tmp/homestarreceived.jpg");

        if(receivedFile.exists()) {
            System.out.println("Deleting file");
            receivedFile.delete();
        }
        receivedFile.createNewFile();

        try(FileOutputStream outputStream = new FileOutputStream(receivedFile, true)) {
            for (Map.Entry<Integer, byte[]> entry : blockByteMap.entrySet()) {
                byte[] packet = entry.getValue();
                outputStream.write(packet);
            }
        }
    }
}
