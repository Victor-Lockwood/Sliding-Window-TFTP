package Client;
import Shared.XorHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.Selector;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class ClientMain {

    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static void main(String[] args) {
        try {
            DatagramChannel client = DatagramChannel.open();
            InetSocketAddress serverAddress = new InetSocketAddress(Host, Port);

            client.bind(null);

            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();

            ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
            buffer.putLong(initialKeyHalf);
            buffer.flip();

            client.send(buffer, serverAddress);
            buffer = ByteBuffer.allocate(Long.BYTES);
            client.receive(buffer);
            buffer.flip();

            long receivedHalf = buffer.getLong();
            long generatedKey = XorHandler.initializeXorKey(receivedHalf);

            System.out.println("Generated key: " + generatedKey);

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
