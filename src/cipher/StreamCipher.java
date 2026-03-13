package cipher;

import generator.StreamGenerator;

/**
 * Synchronous stream cipher: encryption and decryption by XOR with a keystream.
 * <p>
 * The same generator (with the same seed) must be used for both encrypt and
 * decrypt. Because XOR is symmetric (P XOR K XOR K = P), decrypt is the same
 * operation as encrypt.
 * </p>
 *
 * @see generator.StreamGenerator
 * @see generator.LFSR16
 */
public final class StreamCipher {

    private final StreamGenerator generator;

    /**
     * Creates a stream cipher that uses the given generator as the keystream source.
     * The generator is not copied; its state will be advanced by encrypt/decrypt.
     * Call {@link StreamGenerator#reset()} on the generator to reuse the same key.
     *
     * @param generator the keystream generator (e.g. {@link generator.LFSR16})
     */
    public StreamCipher(StreamGenerator generator) {
        if (generator == null) {
            throw new IllegalArgumentException("StreamGenerator cannot be null");
        }
        this.generator = generator;
    }

    /**
     * Encrypts the plaintext by XORing each byte with the next byte from the keystream.
     *
     * @param plaintext the data to encrypt (may be empty, not null)
     * @return a new array of the same length containing the ciphertext
     */
    public byte[] encrypt(byte[] plaintext) {
        if (plaintext == null) {
            throw new IllegalArgumentException("plaintext cannot be null");
        }
        return xorWithKeystream(plaintext);
    }

    /**
     * Decrypts the ciphertext by XORing with the same keystream. For a synchronous
     * stream cipher this is identical to encryption; the generator must be reset
     * to the same seed before calling.
     *
     * @param ciphertext the encrypted data (may be empty, not null)
     * @return a new array of the same length containing the plaintext
     */
    public byte[] decrypt(byte[] ciphertext) {
        if (ciphertext == null) {
            throw new IllegalArgumentException("ciphertext cannot be null");
        }
        return xorWithKeystream(ciphertext);
    }

    /**
     * XORs each byte of the input with the next byte from the generator.
     * Java bytes are signed; we treat them as unsigned for XOR, so we use
     * nextByte() (0–255) and cast to byte for storage.
     */
    private byte[] xorWithKeystream(byte[] data) {
        byte[] result = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            int keyByte = generator.nextByte();
            result[i] = (byte) ((data[i] & 0xFF) ^ keyByte);
        }
        return result;
    }

    /**
     * Returns the underlying keystream generator (e.g. for reset or inspection).
     *
     * @return the stream generator used by this cipher
     */
    public StreamGenerator getGenerator() {
        return generator;
    }
}
