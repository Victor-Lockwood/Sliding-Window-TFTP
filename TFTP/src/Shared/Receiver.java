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

    public static HashMap<Integer, byte[]> receive(String filename, DatagramChannel client, SocketAddress serverAddress, Selector selector, Boolean drop, int windowSize) throws IOException, InterruptedException {
        HashMap<Integer, byte[]> blockByteMap = new HashMap<>();
        boolean gotLast = false;
        boolean dropped = false;
        int lowerBound = 0;
        int largestAcceptableFrame = lowerBound + windowSize;

        while(lowerBound < largestAcceptableFrame) {
            ByteBuffer dataBuffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);
            selector.select();
            client.receive(dataBuffer);
            dataBuffer.flip();

            if(drop) {
                int luckyDrop = ThreadLocalRandom.current().nextInt(100);
                if(luckyDrop == 1)  {
                    dropped = true;
                    continue;
                }
            }

            byte[] opcodes = TFTPPacketry.getOpcode(dataBuffer);

            if(!Arrays.equals(opcodes, Codes.OPCODE_DATA)) {
                continue;
            }

            TFTPPacketry.DataPacket dataPacket = TFTPPacketry.DataPacket.bytesToPacket(dataBuffer);
            int blockNumber = Codes.twoBytesToInt(dataPacket.blockNumber);

//            if(!dropped && blockNumber == 10) {
//                dropped = true;
//
//                continue;
//            }

            //Outside the window
            if(blockNumber <= lowerBound || blockNumber > largestAcceptableFrame) {
                continue;
            }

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

            //See if we got our last packet, set the LAF to that frame's block number
            //Can't quit yet in case of dropped packets that'll get resent
            if(dataPacket.data.length < Codes.MAX_DATA_SIZE && !gotLast) {
                largestAcceptableFrame = blockNumber;
                gotLast = true;
            } else if(!gotLast) {
                largestAcceptableFrame = lowerBound + windowSize;
            }

            TFTPPacketry.AckPacket dataAck = new TFTPPacketry.AckPacket(dataPacket.blockNumber);
            ByteBuffer dataAckBuffer = dataAck.packetToBytes();
            client.send(dataAckBuffer, serverAddress);
        }

        return blockByteMap;
    }
}
