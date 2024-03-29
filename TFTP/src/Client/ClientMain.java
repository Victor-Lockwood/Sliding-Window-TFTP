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
import java.util.HashMap;

public class ClientMain {

    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static void main(String[] args) throws InterruptedException {

        String filename = "homestar.jpg";
        boolean isReadRequest = false;
        int receiveWindowSize = 15;
        boolean drop = true;

        if(args.length > 0) {
            Host = args[0];

            if(args.length > 1) {
                filename = args[1];
            }
            if(args.length > 2) {
                isReadRequest = Boolean.parseBoolean(args[2]);
            }

            if(args.length > 3) {
                receiveWindowSize = Integer.parseInt(args[3]);
            }

            if(args.length > 4) {
                drop = Boolean.parseBoolean(args[4]);
            }
        }

        System.out.println( "TFTP client started with options:" +
                            "\nFilename: " + filename +
                            "\nRead request: " + isReadRequest +
                            "\nWindow size: " + receiveWindowSize +
                            "\nSimulated drops: " + drop + "\n");

        try {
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

            if(isReadRequest) {
                //Send ACK
                buffer = sendFirstAck(client, serverAddress);

                long start = System.nanoTime();
                HashMap<Integer, byte[]> blockByteMap = Receiver.receive(filename, client, serverAddress, selector, drop, receiveWindowSize);
                long elapsed = System.nanoTime() - start;

                FileHandler.processReceivedData(blockByteMap, filename);

                System.out.println("Finished.  Time elapsed: " + elapsed + " ns");
            } else {
                //Send ACK
                buffer = sendFirstAck(client, serverAddress);

                HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap = FileHandler.fileToHashmap(Codes.MAX_DATA_SIZE, filename);
                Sender.startSend(filename, selector, client, serverAddress, buffer, receiveWindowSize, blockPacketMap);

                System.out.println("File sent.");
            }

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static ByteBuffer sendFirstAck(DatagramChannel client, SocketAddress serverAddress) throws IOException {
        ByteBuffer buffer;
        TFTPPacketry.AckPacket ack = new TFTPPacketry.AckPacket(Codes.intToTwoBytes(0));
        buffer = ack.packetToBytes();
        client.send(buffer, serverAddress);
        return buffer;
    }
}
