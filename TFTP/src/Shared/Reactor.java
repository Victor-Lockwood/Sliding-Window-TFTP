package Shared;

import Server.ReadRequestHandler;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.Arrays;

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

            //Get in here, handle OACK
            byte[] opcode = TFTPPacketry.getOpcode(buffer);

            if(Arrays.equals(opcode, Codes.OPCODE_RRQ)) {
                //Read
                new ReadRequestHandler(selector, server, remote, buffer).run();
            } else if(Arrays.equals(opcode, Codes.OPCODE_WRQ)) {
                //Write
                //TODO: Write
            }

        } catch(IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
