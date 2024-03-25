package Shared;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.time.chrono.IsoEra;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ReadRequestHandler {
    public static int MAX_DATA_SIZE = 512;

    //4 is header overhead
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;

    final SocketAddress remote;

    public final Selector selector;

    public final DatagramChannel server;

    public static HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap;

    ByteBuffer buffer;

    public int sendWindowSize;

    public ReadRequestHandler(Selector selector, DatagramChannel server, SocketAddress remote, ByteBuffer buffer, int sendWindowSize) {
        this.selector = selector;
        this.server = server;
        this.remote = remote;
        this.buffer = buffer;
        this.sendWindowSize = sendWindowSize;
    }

    public void run() {
        try {
            //Convert our bytes into a usable structure, extract the key half and generate the initial key
            TFTPPacketry.ReadWritePacket receivedPacket = TFTPPacketry.ReadWritePacket.bytesToPacket(buffer);

            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();
            long generatedKey = XorHandler.initializeXorKey(receivedPacket.keyHalf);
            System.out.println("Generated key: " + generatedKey);

            sendWindowSize = Codes.twoBytesToInt(receivedPacket.windowSize);

            //Build and send the OACK
            TFTPPacketry.OAckPacket oackPacket = new TFTPPacketry.OAckPacket(initialKeyHalf, receivedPacket.isDrop, receivedPacket.windowSize);
            buffer = oackPacket.packetToBytes();

            server.send(buffer, remote);

            //Receive first ACK
            buffer = ByteBuffer.allocate(MAX_PACKET_SIZE);

            int numKeysOack = 0;
            while (numKeysOack == 0) {
                numKeysOack = selector.select(100);

                //Timed out, retransmit OACK
                if(numKeysOack == 0) {
                    buffer.rewind();
                    server.send(buffer, remote);
                }
            }

            //Receive first ack
            server.receive(buffer);
            selector.selectedKeys().clear();

            TFTPPacketry.AckPacket ack = TFTPPacketry.AckPacket.bytesToPacket(buffer);
            System.out.println("Got ack, block number: " + Codes.twoBytesToInt(ack.blockNumber));

            //Break up the file into our hashmap
            blockPacketMap = FileChunker.fileToHashmap(MAX_DATA_SIZE, "/tmp/" + receivedPacket.filename);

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
                ByteBuffer receivedAckBuffer = ByteBuffer.allocate(MAX_PACKET_SIZE);

                selector.select();
                int receivedBlockNumber = 0;

                //if(numKeys > 0) {
                    server.receive(receivedAckBuffer);
                    TFTPPacketry.AckPacket receivedAck = TFTPPacketry.AckPacket.bytesToPacket(receivedAckBuffer);
                    receivedBlockNumber = Codes.twoBytesToInt(receivedAck.blockNumber);

                    TFTPPacketry.DataPacket ackedDataPacket = sentPackets.get(receivedBlockNumber);
                    ackedDataPacket.isAcked = true;
                    System.out.println("Got ack, block number: " + receivedBlockNumber);
                //}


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

            server.close();

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
