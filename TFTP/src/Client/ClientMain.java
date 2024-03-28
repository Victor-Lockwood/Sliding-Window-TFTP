package Client;
import Shared.Codes;
import Shared.Receiver;
import Shared.TFTPPacketry;
import Shared.XorHandler;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.util.Arrays;

public class ClientMain {

    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static void main(String[] args) throws InterruptedException {

        try {
            int receiveWindowSize = 10;
            DatagramChannel client = DatagramChannel.open();
            InetSocketAddress initialAddress = new InetSocketAddress(Host, Port);

            client.bind(null);

            //Set the initial key half on this side
            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();
            System.out.println("Initial key half: " + initialKeyHalf);

            //Create, package and send ORRQ
            TFTPPacketry.ReadWritePacket readRequest = new TFTPPacketry.ReadWritePacket(Codes.OPCODE_RRQ, "homestar.jpg", initialKeyHalf, new byte[]{ (byte)0, (byte) 1}, Codes.intToTwoBytes(receiveWindowSize));
            ByteBuffer buffer = readRequest.packetToBytes();
            client.send(buffer, initialAddress);

            //Get the OACK
            buffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);
            SocketAddress serverAddress = client.receive(buffer);

            byte[] opcode = TFTPPacketry.getOpcode(buffer);
            if(!Arrays.equals(Codes.OPCODE_OACK, opcode)) {
                System.out.println("Did not get OACK.");
                System.exit(1);
            }

            //Convert OACK bytes to usable structure, extract the key half and generate the initial key
            TFTPPacketry.OAckPacket oack = TFTPPacketry.OAckPacket.bytesToPacket(buffer);
            long generatedKey = XorHandler.initializeXorKey(oack.keyHalf);

            System.out.println("Received key half: " + oack.keyHalf);
            System.out.println("Generated key: " + generatedKey);
            System.out.println("Saved key: " + XorHandler.getKey());

            //Send ACK
            TFTPPacketry.AckPacket ack = new TFTPPacketry.AckPacket(Codes.intToTwoBytes(0));
            buffer = ack.packetToBytes();
            client.send(buffer, serverAddress);

            Receiver.receive(receiveWindowSize, client, serverAddress);

            System.out.println("Finished.");

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
