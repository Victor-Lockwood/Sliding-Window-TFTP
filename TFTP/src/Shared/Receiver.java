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
import java.util.concurrent.ThreadLocalRandom;

public class Receiver {

    public static HashMap<Integer, byte[]> receive(String filename, DatagramChannel client, SocketAddress serverAddress, Selector selector, Boolean drop) throws IOException, InterruptedException {
        HashMap<Integer, byte[]> blockByteMap = new HashMap<>();

        int lowerBound = 0;
        int finalFrame = -1;

        while(lowerBound != finalFrame) {
            ByteBuffer dataBuffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);
            selector.select();
            client.receive(dataBuffer);
            dataBuffer.flip();

            if(drop) {
                int luckyDrop = ThreadLocalRandom.current().nextInt(100);
                if(luckyDrop == 1)  {
                    //System.out.println("Dropping");
                    Thread.sleep(15);
                    continue;
                }
            }

            byte[] opcodes = TFTPPacketry.getOpcode(dataBuffer);

            if(!Arrays.equals(opcodes, Codes.OPCODE_DATA)) {
                continue;
            }

            TFTPPacketry.DataPacket dataPacket = TFTPPacketry.DataPacket.bytesToPacket(dataBuffer);
            int blockNumber = Codes.twoBytesToInt(dataPacket.blockNumber);

            //System.out.println("Received block number " + blockNumber);
            if(!blockByteMap.containsKey(blockNumber)) {
                blockByteMap.put(blockNumber, dataPacket.data);
            }

            if(blockNumber == lowerBound + 1) {
                //We got the next ack, check if there were any right after
                int nextStart = blockNumber;
                while (blockByteMap.containsKey(nextStart + 1)) {
                    nextStart++;
                }

                lowerBound = nextStart;
            }

            if(dataPacket.data.length < Codes.MAX_DATA_SIZE) {
                finalFrame = blockNumber;
            }

            TFTPPacketry.AckPacket dataAck = new TFTPPacketry.AckPacket(dataPacket.blockNumber);
            ByteBuffer dataAckBuffer = dataAck.packetToBytes();
            client.send(dataAckBuffer, serverAddress);

            //System.out.println("Sent ack for " + blockNumber);
        }

        return blockByteMap;
    }
}
