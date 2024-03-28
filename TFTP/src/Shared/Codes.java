package Shared;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Opcodes and error codes.  Each is a 2-byte byte array containing the code.
 *
 * Options will be required for drop simulation and key exchange.
 */
public class Codes {
    public static int MAX_DATA_SIZE = 512;

    //4 is header overhead
    public static int MAX_PACKET_SIZE = MAX_DATA_SIZE + 4;

    //*** OPCODES ***

    /**
     * Opcode for a read request.
     */
    public final static byte[] OPCODE_RRQ = {0, 1};

    /**
     * Opcode for a write request.
     */
    public final static byte[] OPCODE_WRQ = {0, 2};

    /**
     * Opcode designating a data packet.
     */
    public final static byte[] OPCODE_DATA = {0, 3};

    /**
     * Opcode designating an acknowledgment packet.
     */
    public final static byte[] OPCODE_ACK = {0, 4};

    /**
     * Opcode designating an error packet.
     */
    public final static byte[] OPCODE_ERROR = {0, 5};

    /**
     * Opcode designating an acknowledgement of selected options.
     */
    public final static byte[] OPCODE_OACK = {0, 6};


    // *** ERROR CODES ***

    /**
     * Not defined, see error message (if any).
     */
    public final static byte[] ERROR_CODE_UNDEFINED = {0, 7};

    /**
     * File not found.
     */
    public final static byte[] ERROR_CODE_FILE_NOT_FOUND = {0, 1};

    /**
     * Access violation.
     */
    public final static byte[] ERROR_CODE_ACCESS_VIO = {0, 2};

    /**
     * Disk full or allocation exceeded.
     */
    public final static byte[] ERROR_CODE_DISK_FULL = {0, 3};

    /**
     * Illegal TFTP operation.
     */
    public final static byte[] ERROR_CODE_ILLEGAL_OP = {0, 4};

    /**
     * Unknown transfer ID.
     */
    public final static byte[] ERROR_CODE_UNKNOWN_ID = {0, 5};

    /**
     * File already exists.
     */
    public final static byte[] ERROR_CODE_FILE_EXISTS = {0, 6};

    /**
     * No such user.
     */
    public final static byte[] ERROR_CODE_NO_USER = {0, 7};

    /**
     * Transfer should be terminated due to option negotiation.
     */
    public final static byte[] ERROR_CODE_OPTION = {0, 8};

    // Modified from:
    // https://stackoverflow.com/questions/1735840/how-do-i-split-an-integer-into-2-byte-binary
    public static byte[] intToTwoBytes(int num) {
        byte[] bytes = new byte[2];
        bytes[1] = (byte) (num & 0xFF);
        bytes[0] = (byte) ((num >>> 8) & 0xFF);

        return bytes;
    }

    // https://stackoverflow.com/questions/4768933/read-two-bytes-into-an-integer
    public static int twoBytesToInt(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.allocate(Integer.BYTES);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.put((byte)0x00);
        buffer.put((byte)0x00);
        buffer.put(bytes[0]);
        buffer.put(bytes[1]);

        buffer.flip();
        return buffer.getInt();
    }
}
