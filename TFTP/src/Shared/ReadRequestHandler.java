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
            int lastAcknowledgementReceived = 0;
            int lastFrameSent = 0;

            //Convert our bytes into a usable structure, extract the key half and generate the initial key
            TFTPPacketry.ReadWritePacket receivedPacket = TFTPPacketry.ReadWritePacket.bytesToPacket(buffer);

            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();
            long generatedKey = XorHandler.initializeXorKey(receivedPacket.keyHalf);
            System.out.println("Generated key: " + generatedKey);

            //Build and send the OACK
            TFTPPacketry.OAckPacket oackPacket = new TFTPPacketry.OAckPacket(initialKeyHalf);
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

            //Transmit the hashmap
            blockPacketMap.forEach((blockNumber, packet) -> {
                ByteBuffer packetBuffer = packet.packetToBytes();

                try {
                    int numKeys = 0;
                    ByteBuffer receivedAckBuffer;
                    boolean retransmitted = false;

                    do {
                        server.send(packetBuffer, remote);
                        receivedAckBuffer = ByteBuffer.allocate(MAX_PACKET_SIZE);

                        numKeys = selector.select(10);
                        if(numKeys == 0) {
                            System.out.println("Timed out, retransmitting block #" + blockNumber);
                            retransmitted = true;

                            //THANK YOU TO DOMINIC ALTAMURA!!!!
                            //MAKE SURE YOU DO THIS IN A RETRY OR YOUR POSITION IS SCREWED UP AFTER THE ATTEMPTED SEND!
                            packetBuffer.rewind();
                        }

                        selector.selectedKeys().clear();
                    } while(numKeys == 0);

                    server.receive(receivedAckBuffer);

                    TFTPPacketry.AckPacket ackToDataPacket = TFTPPacketry.AckPacket.bytesToPacket(receivedAckBuffer);
                    System.out.println("Received ACK for block " + Codes.twoBytesToInt(ackToDataPacket.blockNumber));

                } catch (IOException e) {
                    System.err.println("Couldn't get I/O for connection.");
                    e.printStackTrace();
                    System.exit(-1);
                }
            });
        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
