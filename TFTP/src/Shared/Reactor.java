package Shared;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Set;

public class Reactor implements Runnable {
    public static int MAX_DATA_SIZE = 512;

    //4 is header overhead
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;

    public static String Host = "127.0.0.1";
    public static int Port = 26900;

//    final DatagramChannel server;
//
//    final InetSocketAddress iAdd;
//
//    final Selector selector;

    final SocketAddress remote;

    ByteBuffer buffer;

    public Reactor(SocketAddress remote, ByteBuffer buffer) {
//        this.server = channel;
//        this.selector = selector;
        this.remote = remote;
        this.buffer = buffer;
    }

    public void run() {
        try {
            Selector selector = Selector.open();
            DatagramChannel server = DatagramChannel.open();
            server.bind(null);
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_READ);

            //Get in here, handle OACK

            //Convert our bytes into a usable structure, extract the key half and generate the initial key
            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();

            byte[] opcode = TFTPPacketry.getOpcode(buffer);
            //TODO: Setup for passing to handlers
            if(Arrays.equals(opcode, Codes.OPCODE_RRQ)) {
                //Read
            } else if(Arrays.equals(opcode, Codes.OPCODE_WRQ)) {
                //Write
            }
            TFTPPacketry.ReadWritePacket receivedPacket = TFTPPacketry.ReadWritePacket.bytesToPacket(buffer);

            long receivedKeyHalf = receivedPacket.keyHalf;
            System.out.println("Received key half: " + receivedKeyHalf);
            long generatedKey = XorHandler.initializeXorKey(receivedKeyHalf);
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

            //Load in our file
            File file = new File("/tmp/" + receivedPacket.filename);
            long fileSize = file.length();
            FileInputStream fileStream = new FileInputStream(file);

            int block = 1;
            while (fileStream.available() != 0) {
                if (fileStream.available() > MAX_DATA_SIZE) {
                    byte[] chunkBytes = new byte[MAX_DATA_SIZE];

                    fileStream.read(chunkBytes);

                    TFTPPacketry.DataPacket packet = new TFTPPacketry.DataPacket(Codes.intToTwoBytes(block), chunkBytes);
                    ByteBuffer dataBuffer = packet.packetToBytes();

                    server.send(dataBuffer, remote);
                } else {
                    byte[] chunkBytes = new byte[fileStream.available()];
                    fileStream.read(chunkBytes);

                    TFTPPacketry.DataPacket packet = new TFTPPacketry.DataPacket(Codes.intToTwoBytes(block), chunkBytes);
                    ByteBuffer dataBuffer = packet.packetToBytes();

                    server.send(dataBuffer, remote);
                }

                ByteBuffer receivedAckBuffer = ByteBuffer.allocate(MAX_PACKET_SIZE);
                selector.select();
                selector.selectedKeys().clear();
                server.receive(receivedAckBuffer);

                TFTPPacketry.AckPacket ackToDataPacket = TFTPPacketry.AckPacket.bytesToPacket(receivedAckBuffer);
                System.out.println("Received ACK for block " + Codes.twoBytesToInt(ackToDataPacket.blockNumber));

                block++;
            }


            fileStream.close();
        } catch(IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
