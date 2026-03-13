package generator;

/**
 * Interface for a synchronous stream generator used in stream ciphers.
 * <p>
 * A stream generator produces a deterministic sequence of bits (or bytes) from
 * an initial seed. The same seed always yields the same sequence, enabling
 * symmetric encryption and decryption when both sides use the same key/seed.
 * </p>
 *
 * @see generator.LFSR16
 * @see cipher.StreamCipher
 */
public interface StreamGenerator {

    /**
     * Produces the next single bit (0 or 1) from the generator and advances
     * the internal state.
     *
     * @return the next bit, either 0 or 1
     */
    int nextBit();

    /**
     * Produces the next byte (0–255) by concatenating 8 bits from the generator.
     * The first bit from {@link #nextBit()} becomes the LSB of the returned byte.
     *
     * @return the next byte as an unsigned value in the range 0–255
     */
    int nextByte();

    /**
     * Resets the generator to its initial state (the seed used at construction
     * or last {@code setSeed}). The next call to {@link #nextBit()} or
     * {@link #nextByte()} will produce the same values as after initialization.
     */
    void reset();

    /**
     * Generates a full keystream of the given length (in bytes). Useful for
     * testing and for one-shot encryption of a known length.
     *
     * @param lengthInBytes number of bytes to generate
     * @return array of keystream bytes (length {@code lengthInBytes})
     */
    byte[] generateKeystream(int lengthInBytes);
}
