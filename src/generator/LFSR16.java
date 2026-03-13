package generator;

/**
 * A 16-bit Linear Feedback Shift Register (LFSR) implementing {@link StreamGenerator}.
 * <p>
 * <b>LFSR mathematics</b>
 * <ul>
 *   <li>The register holds 16 bits. We number positions 1 (LSB) to 16 (MSB).</li>
 *   <li>The feedback polynomial is: x^16 + x^14 + x^13 + x^11 + 1.</li>
 *   <li>So the feedback taps are at positions 16, 14, 13, and 11.</li>
 *   <li>Each clock: feedback bit f = b_16 XOR b_14 XOR b_13 XOR b_11. The register
 *       shifts right; the old LSB is "output", and f becomes the new MSB.</li>
 *   <li>State update: state = (state &gt;&gt; 1) | (f &lt;&lt; 15), with state kept in 16 bits.</li>
 * </ul>
 * The all-zero state is invalid (it would never change); the seed is validated at construction.
 */
public final class LFSR16 implements StreamGenerator {

    /** Number of bits in the register. */
    public static final int REGISTER_BITS = 16;

    /** Mask to keep only the lower 16 bits (unsigned). */
    private static final int MASK_16 = 0xFFFF;

    /**
     * Tap positions in the polynomial x^16 + x^14 + x^13 + x^11 + 1.
     * Position 1 is the LSB; position 16 is the MSB.
     */
    private static final int TAP_16 = 16;
    private static final int TAP_14 = 14;
    private static final int TAP_13 = 13;
    private static final int TAP_11 = 11;

    /** Number of bits per byte for building nextByte(). */
    private static final int BITS_PER_BYTE = 8;

    /** Current 16-bit register state (only lower 16 bits are used). */
    private int register;

    /** Initial seed, kept for reset(). */
    private final int initialSeed;

    /**
     * Builds an LFSR with the given 16-bit seed.
     *
     * @param seed initial state (only lower 16 bits used). Must not be zero.
     * @throws IllegalArgumentException if seed is zero (all-zero state is a fixed point)
     */
    public LFSR16(int seed) {
        int s = seed & MASK_16;
        if (s == 0) {
            throw new IllegalArgumentException("LFSR seed cannot be zero");
        }
        this.register = s;
        this.initialSeed = s;
    }

    /**
     * Computes the feedback bit from the current tap positions.
     * f = b_16 XOR b_14 XOR b_13 XOR b_11 (each b_i is 0 or 1).
     */
    private int feedback() {
        int b16 = (register >> (TAP_16 - 1)) & 1;
        int b14 = (register >> (TAP_14 - 1)) & 1;
        int b13 = (register >> (TAP_13 - 1)) & 1;
        int b11 = (register >> (TAP_11 - 1)) & 1;
        return b16 ^ b14 ^ b13 ^ b11;
    }

    /**
     * Performs one LFSR step: output the LSB, then shift right and insert
     * the feedback bit as the new MSB.
     *
     * @return the bit that was at position 1 (LSB) before the shift
     */
    private int step() {
        int outputBit = register & 1;
        int f = feedback();
        register = ((register >> 1) | (f << (REGISTER_BITS - 1))) & MASK_16;
        return outputBit;
    }

    @Override
    public int nextBit() {
        return step();
    }

    @Override
    public int nextByte() {
        int byteValue = 0;
        for (int i = 0; i < BITS_PER_BYTE; i++) {
            byteValue |= step() << i;
        }
        return byteValue & 0xFF;
    }

    @Override
    public void reset() {
        register = initialSeed;
    }

    @Override
    public byte[] generateKeystream(int lengthInBytes) {
        if (lengthInBytes < 0) {
            throw new IllegalArgumentException("lengthInBytes must be non-negative");
        }
        byte[] keystream = new byte[lengthInBytes];
        for (int i = 0; i < lengthInBytes; i++) {
            keystream[i] = (byte) nextByte();
        }
        return keystream;
    }

    /**
     * Returns the current 16-bit state (for testing). Lower 16 bits only.
     *
     * @return current register value in [1, 65535]
     */
    int getState() {
        return register & MASK_16;
    }
}
