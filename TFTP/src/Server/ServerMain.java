package Server;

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

            ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
            SocketAddress remote = server.receive(buffer);
            buffer.flip();

            Long received = buffer.getLong();

            System.out.println(received);

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
