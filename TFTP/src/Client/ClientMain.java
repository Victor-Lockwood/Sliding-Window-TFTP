package Client;
import Shared.*;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.Arrays;

public class ClientMain {

    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static void main(String[] args) throws InterruptedException {

        try {
            //TODO: Make these command line arguments
            int receiveWindowSize = 10;
            Boolean drop = false;
            String filename = "homestar.jpg";
            boolean isReadRequest = false;

            Selector selector = Selector.open();
            DatagramChannel client = DatagramChannel.open();
            client.bind(null);
            client.configureBlocking(false);
            client.register(selector, SelectionKey.OP_READ);
            InetSocketAddress initialAddress = new InetSocketAddress(Host, Port);

            //Set the initial key half on this side
            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();
            System.out.println("Initial key half: " + initialKeyHalf);

            //Create, package and send ORRQ
            byte[] packetOpcode = Codes.OPCODE_RRQ;
            if(!isReadRequest) {
                packetOpcode = Codes.OPCODE_WRQ;
            }

            TFTPPacketry.ReadWritePacket readRequest = new TFTPPacketry.ReadWritePacket(packetOpcode, filename, initialKeyHalf, new byte[]{ (byte)0, (byte) 1}, Codes.intToTwoBytes(receiveWindowSize));
            ByteBuffer buffer = readRequest.packetToBytes();
            client.send(buffer, initialAddress);

            //Get the OACK
            buffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);
            selector.select();
            SocketAddress serverAddress = client.receive(buffer);

            byte[] opcode = TFTPPacketry.getOpcode(buffer);
            if(!Arrays.equals(Codes.OPCODE_OACK, opcode)) {
                System.out.println("Did not get OACK.");
                System.exit(1);
            }

            //Convert OACK bytes to usable structure, extract the key half and generate the initial key
            TFTPPacketry.OAckPacket oack = TFTPPacketry.OAckPacket.bytesToPacket(buffer);
            long generatedKey = XorHandler.initializeXorKey(oack.keyHalf);

            //Send ACK
            TFTPPacketry.AckPacket ack = new TFTPPacketry.AckPacket(Codes.intToTwoBytes(0));
            buffer = ack.packetToBytes();
            client.send(buffer, serverAddress);

            if(isReadRequest) {
                Receiver.receive(filename, client, serverAddress, selector, drop);
            } else {
                Sender.startSend(filename, selector, client, serverAddress, buffer, receiveWindowSize);
            }


            System.out.println("Finished.");

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
