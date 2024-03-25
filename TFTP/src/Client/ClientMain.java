package Client;
import Shared.Codes;
import Shared.TFTPPacketry;
import Shared.XorHandler;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.Selector;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class ClientMain {

    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static int MAX_DATA_SIZE = 512;
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;

    public static ConcurrentHashMap<Integer, byte[]> blockByteMap;


    public static void main(String[] args) throws InterruptedException {
        blockByteMap = new ConcurrentHashMap<>();

        try {
            //TODO: Send this in the handshake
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
            buffer = ByteBuffer.allocate(MAX_PACKET_SIZE);
            SocketAddress serverAddress = client.receive(buffer);

            System.out.println(serverAddress);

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

            boolean finished = false;
            boolean dropOne = false;

            int largestAcceptableFrame = receiveWindowSize;
            int lastFrameReceived = 0;

            while(!finished) {
                ByteBuffer dataBuffer = ByteBuffer.allocate(MAX_PACKET_SIZE);
                client.receive(dataBuffer);
                dataBuffer.flip();

                //TODO: Uncomment for drop simulation
                int luckyDrop = ThreadLocalRandom.current().nextInt(100);
                if(luckyDrop == 1)  {
                    System.out.println("Dropping");
                    Thread.sleep(15);
                    continue;
                }

                byte[] opcodes = TFTPPacketry.getOpcode(dataBuffer);
                //TODO: Handle error codes appropriately
                if(!Arrays.equals(opcodes, Codes.OPCODE_DATA)) {
                    continue;
                }

                TFTPPacketry.DataPacket dataPacket = TFTPPacketry.DataPacket.bytesToPacket(dataBuffer);
                int blockNumber = Codes.twoBytesToInt(dataPacket.blockNumber);

                if(blockNumber == 20 && !dropOne) {
                    dropOne = true;
                    Thread.sleep(15);
                    continue;
                }

                System.out.println("Received block number " + blockNumber);
                if(!blockByteMap.containsKey(blockNumber)) {
                    lastFrameReceived = blockNumber;
                    blockByteMap.put(blockNumber, dataPacket.data);
                    largestAcceptableFrame = lastFrameReceived + receiveWindowSize;
                } else {
                    System.out.println("Duplicated packet, discarding.  Block #" + blockNumber);
                }

                if(dataPacket.data.length < MAX_DATA_SIZE) finished = true;

                TFTPPacketry.AckPacket dataAck = new TFTPPacketry.AckPacket(dataPacket.blockNumber);
                ByteBuffer dataAckBuffer = dataAck.packetToBytes();
                client.send(dataAckBuffer, serverAddress);
            }

            File receivedFile = new File("/tmp/homestarreceived.jpg");
            receivedFile.createNewFile();

            for(int i = 1; i <= blockByteMap.size(); i++) {
                try(FileOutputStream outputStream = new FileOutputStream(receivedFile, true)) {
                    outputStream.write(blockByteMap.get(i));
                }
            }

            System.out.println("Finished.");

        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
