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

        public final String option1 = "key";
        
        public final String option2 = "drop";
        
        public final String option3 = "winsize";

        public long keyHalf;

        public byte[] isDrop;
        
        public byte[] windowSize;

        public ReadWritePacket(){}

        public ReadWritePacket(byte[] opcode, String filename, long keyHalf, byte[] isDrop, byte[] windowSize) {
            this.opcode = opcode;
            this.filename = filename;
            this.keyHalf = keyHalf;
            this.isDrop = isDrop;
            this.windowSize = windowSize;
        }

        public ByteBuffer packetToBytes() {
            byte[] filenameBytes = this.filename.getBytes();
            byte[] modeBytes = this.mode.getBytes();
            byte[] option1Bytes = this.option1.getBytes();
            byte[] option2Bytes = this.option2.getBytes();
            byte[] option3bytes = this.option3.getBytes();

            //The +4 is for the terminators
            int packetLength = opcode.length + filenameBytes.length + modeBytes.length + option1Bytes.length + Long.BYTES + option2Bytes.length + isDrop.length + option3bytes.length + windowSize.length + 7;

            ByteBuffer buffer = ByteBuffer.allocate(packetLength);

            buffer.put(opcode);
            buffer.put(filenameBytes);
            buffer.put(terminator);
            buffer.put(modeBytes);
            buffer.put(terminator);
            buffer.put(option1Bytes);
            buffer.put(terminator);
            buffer.putLong(keyHalf);
            buffer.put(terminator);
            buffer.put(option2Bytes);
            buffer.put(terminator);
            buffer.put(isDrop);
            buffer.put(terminator);
            buffer.put(option3bytes);
            buffer.put(terminator);
            buffer.put(windowSize);
            buffer.flip();

            return buffer;
        }

        public static ReadWritePacket bytesToPacket(ByteBuffer buffer) {

            ReadWritePacket packet = new ReadWritePacket();
            byte[] bytes = buffer.array();

            packet.opcode = new byte[]{bytes[0], bytes[1]};

            int cursor = 2;

            String[] names = new String[3];

            //Get the filename and the other strings out
            //I really only need the filename, but at least this way I have the cursor set for the keyhalf position
            for(int j = 0; j < 3; j++) {
                cursor = getStringFromBuffer(cursor, bytes, packet.terminator, names, j);
            }

            packet.filename = names[0];
            packet.keyHalf = buffer.getLong(cursor);
            cursor += Long.BYTES;
            cursor++;

            String[] options = new String[2];
            cursor = getStringFromBuffer(cursor, bytes, packet.terminator, options, 0);

            buffer.position(cursor);
            packet.isDrop = new byte[2];
            buffer.get(packet.isDrop);

            cursor+= 3;

            cursor = getStringFromBuffer(cursor, bytes, packet.terminator, options, 1);

            buffer.position(cursor);
            packet.windowSize = new byte[2];
            buffer.get(packet.windowSize);

            return packet;
        }


    }

    /**
     * Data packet.  Associated opcode is 0x3.
     */
    public static class DataPacket {
        public final byte[] opcode = Codes.OPCODE_DATA;

        /**
         * This field should be 2 bytes.
         */
        public byte[] blockNumber;

        public byte[] data;

        public boolean isAcked = false;

        public long timeSent = 0;

        public DataPacket(){}

        public DataPacket(byte[] blockNumber, byte[] data) {
            this.blockNumber = blockNumber;
            this.data = data;
        }

        public ByteBuffer packetToBytes() {
            ByteBuffer buffer = ByteBuffer.allocate(this.opcode.length + this.blockNumber.length + this.data.length);
            buffer.put(this.opcode);
            buffer.put(this.blockNumber);
            buffer.put(this.data);
            buffer.flip();

            return buffer;
        }

        /**
         * Convert bytes in a buffer to a DataPacket.
         * @param buffer The ByteBuffer containing our data.
         * @return A filled DataPacket
         */
        public static DataPacket bytesToPacket(ByteBuffer buffer) {
            DataPacket packet = new DataPacket();
            byte[] bytes = buffer.array();
            packet.blockNumber = new byte[2];

            buffer.position(2);
            buffer.get(packet.blockNumber);

            packet.data = new byte[(buffer.limit() - buffer.position())];

            buffer.get(packet.data);

            return packet;
        }
    }

    /**
     * ACK packet.  ACK packets that aren't duplicate ACKs and any for termination are acknowledged
     * except in the event of a timeout.
     * <p>
     * Data packets acknowledge RRQ and ACK packets.
     * ACK packets acknowledge WRQ (blockNumber = 0) and Data packets (blockNumber echoed).
     */
    public static class AckPacket {
        public final byte[] opcode = Codes.OPCODE_ACK;

        /**
         * Echoes the block number of the data packet being acknowledged.
         */
        public byte[] blockNumber;

        public AckPacket() {}

        public AckPacket(byte[] blockNumber) { this.blockNumber = blockNumber; }

        public ByteBuffer packetToBytes() {
            ByteBuffer buffer = ByteBuffer.allocate(opcode.length + blockNumber.length);
            buffer.put(opcode);
            buffer.put(blockNumber);
            buffer.flip();

            return buffer;
        }


        public static AckPacket bytesToPacket(ByteBuffer buffer) {
            //Well at least this one is short.
            AckPacket ackPacket = new AckPacket();

            buffer.position(2);
            ackPacket.blockNumber = new byte[2];
            buffer.get(ackPacket.blockNumber);

            return ackPacket;
        }
    }

    public static class OAckPacket {

        public final byte[] opcode = Codes.OPCODE_OACK;

        public final byte terminator = 0x0;

        public final String option1 = "key";

        public final String option2 = "drop";

        public final String option3 = "winsize";

        public long keyHalf;

        public byte[] isDrop;

        public byte[] windowSize;

        public OAckPacket() {}

        public OAckPacket(long keyHalf, byte[] isDrop, byte[] windowSize) {
            this.keyHalf = keyHalf;
            this.isDrop = isDrop;
            this.windowSize = windowSize;
        }

        public ByteBuffer packetToBytes() {
            byte[] option1Bytes = this.option1.getBytes();
            byte[] option2Bytes = this.option2.getBytes();
            byte[] option3Bytes = this.option3.getBytes();

            //2 terminators for acking 1 option
            int packetLength = this.opcode.length + option1Bytes.length + Long.BYTES + option2Bytes.length + isDrop.length + option3Bytes.length + windowSize.length + 5;

            ByteBuffer buffer = ByteBuffer.allocate(packetLength);

            buffer.put(this.opcode);
            buffer.put(option1Bytes);
            buffer.put(this.terminator);
            buffer.putLong(this.keyHalf);
            buffer.put(this.terminator);
            buffer.put(option2Bytes);
            buffer.put(this.terminator);
            buffer.put(this.isDrop);
            buffer.put(this.terminator);
            buffer.put(option3Bytes);
            buffer.put(this.terminator);
            buffer.put(this.windowSize);
            buffer.flip();

            return buffer;
        }

        public static OAckPacket bytesToPacket(ByteBuffer buffer) {
            OAckPacket packet = new OAckPacket();

            byte[] bytes = buffer.array();

            //Don't need to pull out the opcode
            int cursor = 2;

            //Set the cursor
            for(int i = cursor; i < bytes.length; i++) {
                if(bytes[i] == packet.terminator) {
                    cursor = i+1;
                    break;
                }
            }

            packet.keyHalf = buffer.getLong(cursor);
            cursor += Long.BYTES;
            cursor++;

            String[] options = new String[2];
            cursor = getStringFromBuffer(cursor, bytes, packet.terminator, options, 0);

            buffer.position(cursor);
            packet.isDrop = new byte[2];
            buffer.get(packet.isDrop);

            cursor+= 3;

            cursor = getStringFromBuffer(cursor, bytes, packet.terminator, options, 1);

            buffer.position(cursor);
            packet.windowSize = new byte[2];
            buffer.get(packet.windowSize);


            return packet;
        }
    }

    public static class ErrorPacket {
        public final byte[] opcode = Codes.OPCODE_ERROR;

        public byte[] errorCode;

        public String errorMessage;

        public final byte terminator = 0x0;

        public ErrorPacket() {}

        public ErrorPacket(byte[] errorCode, String errorMessage) {
            this.errorCode = errorCode;
            this.errorMessage = errorMessage;
        }

        public ByteBuffer packetToBytes() {
            byte[] errorMessageBytes = this.errorMessage.getBytes();

            //The +1 is for the terminator
            int packetLength = this.opcode.length + this.errorCode.length + errorMessageBytes.length + 1;

            ByteBuffer buffer = ByteBuffer.allocate(packetLength);
            buffer.put(this.opcode);
            buffer.put(this.errorCode);
            buffer.put(errorMessageBytes);
            buffer.put(terminator);
            buffer.flip();

            return buffer;
        }

        public static ErrorPacket bytesToPacket(ByteBuffer buffer) {
            ErrorPacket packet = new ErrorPacket();

            packet.errorCode = new byte[2];
            buffer.position(2);
            buffer.get(packet.errorCode, 0, 2);

            int cursor = 4;

            StringBuilder stringBuilder = new StringBuilder();

            for(int i = cursor; i < buffer.array().length; i++) {

                if(buffer.array()[i] == packet.terminator) {
                    cursor = i+1;
                    packet.errorMessage = stringBuilder.toString();
                    break;
                }

                byte[] charSeq = new byte[]{buffer.array()[i]};
                stringBuilder.append(new String(charSeq));
            }

            return packet;
        }

    }

    public static byte[] getOpcode(ByteBuffer buffer) {
        byte[] bytes = buffer.array();

        return new byte[]{bytes[0], bytes[1]};
    }

    private static int getStringFromBuffer(int cursor, byte[] bytes, byte terminator, String[] names, int j) {
        StringBuilder stringBuilder = new StringBuilder();

        for(int i = cursor; i < bytes.length; i++) {

            if(bytes[i] == terminator) {
                cursor = i+1;
                names[j] = stringBuilder.toString();
                break;
            }

            byte[] charSeq = new byte[]{bytes[i]};
            stringBuilder.append(new String(charSeq));
        }
        return cursor;
    }


    //TODO: Get rid of this when you're done testing stuff.
//    public static void main(String[] args) {
//
////        ReadWritePacket packet = new ReadWritePacket(Codes.OPCODE_RRQ, "homestar.jpg", 100);
////        ByteBuffer buffer = packet.packetToBytes();
////
////        ReadWritePacket returnedPacket = ReadWritePacket.bytesToPacket(buffer);
//
////        byte[] conversion = Codes.intToTwoBytes(15);
////        int num = Codes.twoBytesToInt(conversion);
//
//        DataPacket packet = new DataPacket(Codes.intToTwoBytes(100), new byte[]{(byte) 0x0, (byte) 0x1, (byte) 0x2});
//        ByteBuffer buffer = ByteBuffer.allocate(512);
//        buffer.put(packet.packetToBytes());
//        buffer.flip();
//        DataPacket returned = DataPacket.bytesToPacket(buffer);
//
//        System.out.println("[[FREE KR0MER!!]]");
//    }
}
