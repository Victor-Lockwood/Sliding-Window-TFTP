package Server;

import Shared.XorHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;

public class ServerMain {
    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static void main(String[] args) {
        try {
            DatagramChannel server = DatagramChannel.open();
            InetSocketAddress iAdd = new InetSocketAddress(Host, Port);
            server.bind(iAdd);
            System.out.println("Server started: " + iAdd);

            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();

            ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
            SocketAddress remote = server.receive(buffer);
            System.out.println("Received connection on: " + iAdd);

            buffer.flip();

            long receivedKeyHalf = buffer.getLong();

            System.out.println("Received key half: " + receivedKeyHalf);

            buffer = ByteBuffer.allocate(Long.BYTES);
            buffer.putLong(initialKeyHalf);
            buffer.flip();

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
