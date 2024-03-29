package Server;

import Shared.*;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.Arrays;
import java.util.HashMap;

public class Reactor implements Runnable {

    final SocketAddress remote;

    ByteBuffer buffer;

    public Reactor(SocketAddress remote, ByteBuffer buffer) {
        this.remote = remote;
        this.buffer = buffer;
    }

    public void run() {
        try {
            Selector selector = Selector.open();
            DatagramChannel server = DatagramChannel.open();
            server.bind(null);
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_READ);

            //Convert our bytes into a usable structure, extract the key half and generate the initial key
            TFTPPacketry.ReadWritePacket receivedPacket = TFTPPacketry.ReadWritePacket.bytesToPacket(buffer);
            byte[] opcode = receivedPacket.opcode;
            int windowSize = Codes.twoBytesToInt(receivedPacket.windowSize);
            String filename = receivedPacket.filename;

            boolean drop = Arrays.equals(receivedPacket.isDrop, new byte[]{(byte) 0, (byte) 1});

            long initialKeyHalf = XorHandler.setInitialClientKeyHalf();
            long generatedKey = XorHandler.initializeXorKey(receivedPacket.keyHalf);
            //System.out.println("Generated key: " + generatedKey);


            if(Arrays.equals(opcode, Codes.OPCODE_RRQ)) {
                //Read
                //Break up the file into our hashmap
                HashMap<Integer, TFTPPacketry.DataPacket> blockPacketMap = FileHandler.fileToHashmap(Codes.MAX_DATA_SIZE, "/tmp/" + filename);
                sendOackAndGetFirstAck(initialKeyHalf, receivedPacket, server, selector);
                Sender.startSend(filename, selector, server, remote, buffer, windowSize, blockPacketMap);

                System.out.println("File sent.");
            } else if(Arrays.equals(opcode, Codes.OPCODE_WRQ)) {
                //Write
                sendOackAndGetFirstAck(initialKeyHalf, receivedPacket, server, selector);

                long start = System.nanoTime();
                HashMap<Integer, byte[]> blockPacketMap = Receiver.receive(filename, server, remote, selector, drop);
                long elapsed = System.nanoTime() - start;
                FileHandler.processReceivedData(blockPacketMap, filename);

                System.out.println("Finished.  Time elapsed: " + elapsed + " ns");
            }

        } catch(IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private void sendOackAndGetFirstAck(long initialKeyHalf, TFTPPacketry.ReadWritePacket receivedPacket, DatagramChannel server, Selector selector) throws IOException {
        //Build and send the OACK
        TFTPPacketry.OAckPacket oackPacket = new TFTPPacketry.OAckPacket(initialKeyHalf, receivedPacket.isDrop, receivedPacket.windowSize);
        buffer = oackPacket.packetToBytes();

        server.send(buffer, remote);

        //Receive first ACK
        buffer = ByteBuffer.allocate(Codes.MAX_PACKET_SIZE);

        int numKeysOack = 0;
        while (numKeysOack == 0) {
            numKeysOack = selector.select(100);

            //Timed out, retransmit OACK
            if(numKeysOack == 0) {
                buffer.rewind();
                server.send(buffer, remote);
            }
        }
    }
}
