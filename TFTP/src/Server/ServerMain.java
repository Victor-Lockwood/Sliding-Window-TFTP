package Server;

import Shared.Codes;
import Shared.TFTPPacketry;
import Shared.XorHandler;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ServerMain {
    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static int MAX_DATA_SIZE = 512;

    //4 is header overhead
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;


    public static void main(String[] args) {
        try {

            //Start it all up
            Selector selector = Selector.open();
            DatagramChannel server = DatagramChannel.open();
            InetSocketAddress iAdd = new InetSocketAddress(Host, Port);
            server.bind(iAdd);
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_READ);

            System.out.println("Server started: " + iAdd);

            //Initialize our key half
            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();

            //Receive our first packet, should be ORRQ or OWRQ
            ByteBuffer buffer = ByteBuffer.allocate(MAX_PACKET_SIZE);

            int keyNum = selector.select(10000);

            SocketAddress remote = null;

            if(keyNum == 0) {
                System.out.println("Timed out.");
            } else {
                Boolean done = false;
                while(!done) {
                    Set<SelectionKey> keys = selector.selectedKeys();
                    Iterator<SelectionKey> iter = keys.iterator();

                    while(iter.hasNext()) {
                        SelectionKey key = iter.next();
                        if(key.isReadable()) {
                            remote = server.receive(buffer);
                            done = true;
                            break;
                        }
                    }
                }
            }


            System.out.println("Received connection on: " + iAdd);

            buffer.flip();

            //Convert our bytes into a usable structure, extract the key half and generate the initial key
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
            server.receive(buffer);
            TFTPPacketry.AckPacket ack = TFTPPacketry.AckPacket.bytesToPacket(buffer);
            System.out.println("Got ack, block number: " + Codes.twoBytesToInt(ack.blockNumber));

            //Load in our file
            File file = new File("/tmp/" + receivedPacket.filename);
            long fileSize = file.length();
            FileInputStream fileStream = new FileInputStream(file);

            int block = 1;
            while(fileStream.available() != 0) {
                if(fileStream.available() > MAX_DATA_SIZE) {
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
                server.receive(receivedAckBuffer);

                TFTPPacketry.AckPacket ackToDataPacket = TFTPPacketry.AckPacket.bytesToPacket(receivedAckBuffer);
                System.out.println("Received ACK for block " + Codes.twoBytesToInt(ackToDataPacket.blockNumber));

                block++;
            }



            fileStream.close();

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
