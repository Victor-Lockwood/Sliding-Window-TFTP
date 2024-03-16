package Client;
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

            long thingToSend = 100;
            ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
            buffer.putLong(thingToSend);
            buffer.flip();

            client.send(buffer, serverAddress);

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
