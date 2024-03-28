package Shared;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.Selector;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

public class Sender {

    public static void startSend(TFTPPacketry.ReadWritePacket receivedPacket, Selector selector, DatagramChannel server, SocketAddress remote, ByteBuffer buffer, int sendWindowSize) throws IOException {
        //Receive first ack
        server.receive(buffer);
        selector.selectedKeys().clear();

        TFTPPacketry.AckPacket ack = TFTPPacketry.AckPacket.bytesToPacket(buffer);
        System.out.println("Got ack, block number: " + Codes.twoBytesToInt(ack.blockNumber));

        //Break up the file into our hashmap
        HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap = FileChunker.fileToHashmap(Codes.MAX_DATA_SIZE, "/tmp/" + receivedPacket.filename);

        //https://www.javatpoint.com/sliding-window-protocol-in-java
        int start = 1;
        int numberOfBlocks = blockPacketMap.size();

        int lowerBound = 0;
        int lastFrameSent = 0;
        ConcurrentHashMap<Integer, TFTPPacketry.DataPacket> sentPackets = new ConcurrentHashMap<>();

        while(lowerBound <= numberOfBlocks) {

            //can send so long as lastFrameSent - lastAcknowledgmentReceived is less than or equal to the window size

            //Send out our window
            while(lastFrameSent - lowerBound < sendWindowSize) {
                int nextBlockNum = lastFrameSent + 1;
                TFTPPacketry.DataPacket packetToSend = blockPacketMap.get(nextBlockNum);

                //Nothing left to send, handle remaining acks
                if(packetToSend == null) break;

                server.send(packetToSend.packetToBytes(), remote);
                packetToSend.timeSent = System.currentTimeMillis();
                sentPackets.put(nextBlockNum, packetToSend);

                lastFrameSent = nextBlockNum;

                System.out.println("Sent " + nextBlockNum);
            }

            //Receive an ack
            ByteBuffer receivedAckBuffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);

            selector.select();
            int receivedBlockNumber = 0;

            server.receive(receivedAckBuffer);
            TFTPPacketry.AckPacket receivedAck = TFTPPacketry.AckPacket.bytesToPacket(receivedAckBuffer);
            receivedBlockNumber = Codes.twoBytesToInt(receivedAck.blockNumber);

            TFTPPacketry.DataPacket ackedDataPacket = sentPackets.get(receivedBlockNumber);
            ackedDataPacket.isAcked = true;
            System.out.println("Got ack, block number: " + receivedBlockNumber);

            //Slide the window
            if(receivedBlockNumber == lowerBound + 1) {
                //We got the next ack, check if there were any right after
                int nextStart = receivedBlockNumber;
                while (sentPackets.containsKey(nextStart + 1) && sentPackets.get(nextStart + 1).isAcked) {
                    nextStart++;
                }

                lowerBound = nextStart;
                //System.out.println("\nNew lower bound: " + lowerBound + "\n");
            } else {
                //Check on that next guy.  If we haven't heard from him in a while,
                //resend him
                TFTPPacketry.DataPacket sus = sentPackets.get(lowerBound + 1);
                //System.out.println("Sus packet: " + (lowerBound + 1));
                if(sus == null) continue;
                long elapsed = System.currentTimeMillis() - sus.timeSent;

                if(elapsed >= 10) {
                    System.out.println("Elapsed: " + elapsed);
                    int block = Codes.twoBytesToInt(sus.blockNumber);
                    System.out.println("Retransmitting block number " + block);
                    TFTPPacketry.DataPacket packetToSend = blockPacketMap.get(block);
                    server.send(packetToSend.packetToBytes(), remote);
                    packetToSend.timeSent = System.currentTimeMillis();
                }
            }

        }
    }
}
