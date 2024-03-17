package Shared;

/**
 * Opcodes and error codes.  Each is a 2-byte byte array containing the code.
 *
 * Options will be required for drop simulation and key exchange.
 */
public class Codes {

    //*** OPCODES ***

    /**
     * Opcode for a read request.
     */
    final static byte[] OPCODE_RRQ = {0x0, 0x1};

    /**
     * Opcode for a write request.
     */
    final static byte[] OPCODE_WRQ = {0x0, 0x2};

    /**
     * Opcode designating a data packet.
     */
    final static byte[] OPCODE_DATA = {0x0, 0x3};

    /**
     * Opcode designating an acknowledgment packet.
     */
    final static byte[] OPCODE_ACK = {0x0, 0x4};

    /**
     * Opcode designating an error packet.
     */
    final static byte[] OPCODE_ERROR = {0x0, 0x5};

    /**
     * Opcode designating an acknowledgement of selected options.
     */
    final static byte[] OPCODE_OACK = {0x0, 0x6};


    // *** ERROR CODES ***

    /**
     * Not defined, see error message (if any).
     */
    final static byte[] ERROR_CODE_UNDEFINED = {0x0, 0x0};

    /**
     * File not found.
     */
    final static byte[] ERROR_CODE_FILE_NOT_FOUND = {0x0, 0x1};

    /**
     * Access violation.
     */
    final static byte[] ERROR_CODE_ACCESS_VIO = {0x0, 0x2};

    /**
     * Disk full or allocation exceeded.
     */
    final static byte[] ERROR_CODE_DISK_FULL = {0x0, 0x3};

    /**
     * Illegal TFTP operation.
     */
    final static byte[] ERROR_CODE_ILLEGAL_OP = {0x0, 0x4};

    /**
     * Unknown transfer ID.
     */
    final static byte[] ERROR_CODE_UNKNOWN_ID = {0x0, 0x5};

    /**
     * File already exists.
     */
    final static byte[] ERROR_CODE_FILE_EXISTS = {0x0, 0x6};

    /**
     * No such user.
     */
    final static byte[] ERROR_CODE_NO_USER = {0x0, 0x7};

    /**
     * Transfer should be terminated due to option negotiation.
     */
    final static byte[] ERROR_CODE_OPTION = {0x0, 0x8};
}
