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

public class ReadRequestHandler implements Runnable {
    public static int MAX_DATA_SIZE = 512;

    //4 is header overhead
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;

    final SocketAddress remote;

    public final Selector selector;

    public final DatagramChannel server;

    public static HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap;

    ByteBuffer buffer;

    public ReadRequestHandler(Selector selector, DatagramChannel server, SocketAddress remote, ByteBuffer buffer) {
        this.selector = selector;
        this.server = server;
        this.remote = remote;
        this.buffer = buffer;
    }

    public void run() {
        try {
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

            int keynum = selector.select(10000);

            //TODO: Honestly don;t care much about the keys I don;t think.  Just need to make sure we got something.  The selector is kinda a means to an end for timeouts.
            if(keynum == 0) {
                System.out.println("Timed out");
            } else {
                boolean done = false;
                while(!done) {
                    Set<SelectionKey> keys = selector.selectedKeys();
                    Iterator<SelectionKey> iter = keys.iterator();

                    while (iter.hasNext()) {
                        SelectionKey key = iter.next();
                        if(key.isReadable()) {
                            server.receive(buffer);
                            done = true;
                        }
                    }
                }
            }

            selector.selectedKeys().clear();

            //selector.select();
            //server.receive(buffer);
            TFTPPacketry.AckPacket ack = TFTPPacketry.AckPacket.bytesToPacket(buffer);
            System.out.println("Got ack, block number: " + Codes.twoBytesToInt(ack.blockNumber));

            blockPacketMap = FileChunker.fileToHashmap(MAX_DATA_SIZE, "/tmp/" + receivedPacket.filename);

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

                            //THANK YOU TO DOMINIC ALTAMURA!!!!
                            //MAKE SURE YOU DO THIS IN A RETRY OR YOUR POSITION IS SCREWED UP AFTER THE ATTEMPTED SEND!
                            packetBuffer.rewind();
                            retransmitted = true;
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
