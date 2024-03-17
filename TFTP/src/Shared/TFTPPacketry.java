package Shared;

import java.nio.ByteBuffer;

/**
 * Specs for TFTP packet structure: https://datatracker.ietf.org/doc/html/rfc1350
 */
public class TFTPPacketry {

    /**
     * Packet structure for initializing a connection for RRQ (read) or WRQ (write).
     * Opcodes are 1 and 2, respectively.
     */
    public static class ReadWritePacket {

        public byte[] opcode;

        public String filename;

        public final byte terminator = 0x0;

        public final String mode = "octet";

        public ReadWritePacket(byte[] opcode, String filename) {
            this.opcode = opcode;
            this.filename = filename;
        }

        public byte[] packetToBytes() {
            byte[] filenameBytes = filename.getBytes();
            byte[] modeBytes = mode.getBytes();

            //The +2 is for the terminators
            int packetLength = opcode.length + filenameBytes.length + modeBytes.length + 2;

            byte[] packet = new byte[packetLength];

            int cursor = 0;

            System.arraycopy(opcode, 0, packet, cursor, opcode.length);
            cursor = opcode.length;

            System.arraycopy(filenameBytes, 0, packet, cursor, filenameBytes.length);
            cursor += filenameBytes.length;

            packet[cursor] = terminator;
            cursor++;

            System.arraycopy(modeBytes, 0, packet, cursor, modeBytes.length);
            cursor += modeBytes.length;

            packet[cursor] = terminator;

            return packet;
        }
    }


    //TODO: Get rid of this when you're done testing stuff.
    public static void main(String[] args) {
        byte[] opcode = Codes.OPCODE_ACK;

        ByteBuffer buffer = ByteBuffer.allocate(opcode.length);
        buffer.put(opcode);
        buffer.flip();

        ReadWritePacket packet = new ReadWritePacket(Codes.OPCODE_RRQ, "homestar.jpg");
        byte[] packetBytes = packet.packetToBytes();

        System.out.println("[[FREE KR0MER!!]]");
    }
}
