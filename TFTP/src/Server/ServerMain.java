package Server;

import Shared.TFTPPacketry;
import Shared.XorHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;

public class ServerMain {
    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static int MAX_PACKET_SIZE = 512;

    public static void main(String[] args) {
        try {
            DatagramChannel server = DatagramChannel.open();
            InetSocketAddress iAdd = new InetSocketAddress(Host, Port);
            server.bind(iAdd);
            System.out.println("Server started: " + iAdd);

            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();

            ByteBuffer buffer = ByteBuffer.allocate(MAX_PACKET_SIZE);
            SocketAddress remote = server.receive(buffer);

            System.out.println("Received connection on: " + iAdd);

            buffer.flip();

            TFTPPacketry.ReadWritePacket receivedPacket = TFTPPacketry.ReadWritePacket.bytesToPacket(buffer);

            long receivedKeyHalf = receivedPacket.keyHalf;

            System.out.println("Received key half: " + receivedKeyHalf);

            TFTPPacketry.OAckPacket oackPacket = new TFTPPacketry.OAckPacket(initialKeyHalf);
            buffer = oackPacket.packetToBytes();

            server.send(buffer, remote);

            long generatedKey = XorHandler.initializeXorKey(receivedKeyHalf);

            System.out.println("Generated key: " + generatedKey);

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
