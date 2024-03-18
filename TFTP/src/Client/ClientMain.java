package Client;
import Shared.Codes;
import Shared.TFTPPacketry;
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

    public static int MAX_PACKET_SIZE = 512;

    public static void main(String[] args) {
        try {
            DatagramChannel client = DatagramChannel.open();
            InetSocketAddress serverAddress = new InetSocketAddress(Host, Port);

            client.bind(null);

            //Set the initial key half on this side
            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();
            System.out.println("Initial key half: " + initialKeyHalf);

            TFTPPacketry.ReadWritePacket readRequest = new TFTPPacketry.ReadWritePacket(Codes.OPCODE_RRQ, "homestar.jpg", initialKeyHalf);


            ByteBuffer buffer = readRequest.packetToBytes();

            client.send(buffer, serverAddress);
            buffer = ByteBuffer.allocate(MAX_PACKET_SIZE);
            client.receive(buffer);

            TFTPPacketry.OAckPacket oack = TFTPPacketry.OAckPacket.bytesToPacket(buffer);
            long generatedKey = XorHandler.initializeXorKey(oack.keyHalf);

            System.out.println("Received key half: " + oack.keyHalf);
            System.out.println("Generated key: " + generatedKey);

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
