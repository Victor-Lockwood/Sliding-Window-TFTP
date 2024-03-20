package Server;

import Shared.Reactor;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;

public class ServerMain {
    public static String Host = "127.0.0.1";
    public static int Port = 26900;

    public static int MAX_DATA_SIZE = 512;

    //4 is header overhead
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;


    public static void main(String[] args) {
        try {

            //Start it all up
            DatagramChannel server = DatagramChannel.open();
            InetSocketAddress iAdd = new InetSocketAddress(Host, Port);
            server.bind(iAdd);

            System.out.println("Server started: " + iAdd);

            //Receive our first packet, should be ORRQ or OWRQ
            ByteBuffer buffer = ByteBuffer.allocate(MAX_PACKET_SIZE);


            //Call handler to do the rest
            while(!Thread.interrupted()){
                //Get our handshake

                SocketAddress remote = server.receive(buffer);

                buffer.flip();
                //TODO: Consider an executor service
                new Thread(new Reactor(remote, buffer)).start();
            }


        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
