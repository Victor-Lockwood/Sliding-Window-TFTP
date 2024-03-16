package Client;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.DatagramChannel;
import java.nio.channels.Selector;

public class ClientMain {

    public static String Host = "127.0.0.1";
    public static int Port = 26905;
    public static void main(String[] args) {
        try {
            Selector selector = Selector.open();
            DatagramChannel client = DatagramChannel.open();
            InetSocketAddress serverAddress = new InetSocketAddress(Host, Port);

            client.configureBlocking(false);
            

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
