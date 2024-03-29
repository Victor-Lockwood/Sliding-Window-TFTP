package Shared;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public class XorHandler {

    private static long Key = -1;

    private static long MyInitialKeyHalf = -1;

    private static ByteBuffer keyBuffer;

    private static int counter = 0;

    private static final int KEY_ROTATION_MARKER = 64;

    /**
     * Get the current value of this side's initial half of the key.
     * @return Value of this side's initial half of the key.  Value is -1 if uninitialized.
     */
    public static long getInitialKeyHalf() { return MyInitialKeyHalf; }

    /**
     * Get the shared key.
     * @return Value of the current key.  Value is -1 if uninitialized.
     */
    public static long getKey() { return Key; }

    /**
     * Set this side's initial key half to a random long value.
     * @return Generated key half.
     */
    public static long setInitialClientKeyHalf() {
        MyInitialKeyHalf = ThreadLocalRandom.current().nextLong();
        return MyInitialKeyHalf;
    }

    /**
     * Set the initial shared key to the two halves XORed.
     * @param receivedKey Key half from the other side.
     * @return The generated key.
     */
    public static long initializeXorKey(long receivedKey) {
        Key = receivedKey ^ MyInitialKeyHalf;

        keyBuffer = ByteBuffer.allocate(Long.BYTES);
        keyBuffer.putLong(Key);
        keyBuffer.rewind();
        return Key;
    }


    /**
     * XOR shift the key to generate a new one.  Yoinked from my project 1 code.
     */
    private static void xorShift() {
        Key ^=  Key << 13;
        Key ^= Key >>> 7;
        Key ^= Key << 17;

        keyBuffer = ByteBuffer.allocate(Long.BYTES);
        keyBuffer.putLong(Key);
        keyBuffer.rewind();
    }

    public static byte[] encodeDecodeBytes(byte[] dataToEncode) {
        byte[] encodedBytes = Arrays.copyOf(dataToEncode, dataToEncode.length);


        for(int i = 0; i < encodedBytes.length; i++) {
            byte currentByte = keyBuffer.get();
            encodedBytes[i] ^= currentByte;

            counter++;

            if(counter == KEY_ROTATION_MARKER) {
                xorShift();
            } else if(keyBuffer.position() == keyBuffer.limit()) {
                keyBuffer.rewind();
            }

        }

        return encodedBytes;
    }
}
