import generator.LFSR16;
import generator.StreamGenerator;
import cipher.StreamCipher;

import java.util.Arrays;

/**
 * Demonstration and unit-test style checks for the LFSR-based stream cipher.
 * <p>
 * Shows: seed initialization, encryption, decryption, keystream generation,
 * and simple assertions to verify correctness (decrypt(encrypt(P)) == P,
 * keystream reproducibility after reset, rejection of zero seed).
 * </p>
 */
public final class Main {

    /** Default 16-bit seed for the demo (non-zero). */
    private static final int DEMO_SEED = 0xACE1;

    private static int testsRun = 0;
    private static int testsPassed = 0;

    public static void main(String[] args) {
        System.out.println("=== LFSR Stream Cipher Demo ===\n");

        runDemo();
        System.out.println();
        runUnitTestStyleChecks();

        System.out.println("\n--- Summary ---");
        System.out.println("Tests run: " + testsRun + ", passed: " + testsPassed);
        if (testsRun == testsPassed) {
            System.out.println("All checks passed.");
        } else {
            System.out.println("Some checks failed.");
        }
    }

    /**
     * Initializes the LFSR with a seed, encrypts a message, decrypts it,
     * and prints original, encrypted bytes, and decrypted message.
     */
    private static void runDemo() {
        System.out.println("--- Demo: Encrypt / Decrypt ---");

        StreamGenerator generator = new LFSR16(DEMO_SEED);
        StreamCipher cipher = new StreamCipher(generator);

        String message = "Hello, LFSR!";
        byte[] plaintext = message.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        byte[] ciphertext = cipher.encrypt(plaintext);
        generator.reset();
        byte[] decrypted = cipher.decrypt(ciphertext);

        System.out.println("Original message : " + message);
        System.out.println("Encrypted bytes  : " + bytesToHex(ciphertext));
        System.out.println("Decrypted message: " + new String(decrypted, java.nio.charset.StandardCharsets.UTF_8));

        assertArraysEqual("Decrypted must equal plaintext", plaintext, decrypted);
        pass("Decrypt(Encrypt(plaintext)) == plaintext");
    }

    /**
     * Unit-test style checks: keystream reproducibility, nextByte vs 8×nextBit,
     * full keystream generation, zero-seed rejection.
     */
    private static void runUnitTestStyleChecks() {
        System.out.println("--- Unit-test style checks ---");

        // 1. Keystream reproducibility after reset
        LFSR16 lfsr1 = new LFSR16(DEMO_SEED);
        byte[] firstRun = lfsr1.generateKeystream(16);
        lfsr1.reset();
        byte[] secondRun = lfsr1.generateKeystream(16);
        assertArraysEqual("Keystream must be reproducible after reset", firstRun, secondRun);
        pass("Keystream reproducibility after reset");

        // 2. nextByte() equals 8 bits from nextBit() (LSB first)
        LFSR16 lfsr2 = new LFSR16(0x0001);
        int fromNextByte = lfsr2.nextByte();
        lfsr2.reset();
        int fromBits = 0;
        for (int i = 0; i < 8; i++) {
            fromBits |= lfsr2.nextBit() << i;
        }
        if (fromNextByte != fromBits) {
            fail("nextByte vs 8×nextBit: expected " + fromBits + ", got " + fromNextByte);
        } else {
            pass("nextByte() consistent with 8× nextBit()");
        }

        // 3. Full keystream length and non-zero (for non-zero seed)
        LFSR16 lfsr3 = new LFSR16(DEMO_SEED);
        byte[] keystream = lfsr3.generateKeystream(32);
        if (keystream.length != 32) {
            fail("generateKeystream(32) length: expected 32, got " + keystream.length);
        } else {
            pass("generateKeystream(length) returns correct length");
        }
        boolean hasNonZero = false;
        for (byte b : keystream) {
            if (b != 0) {
                hasNonZero = true;
                break;
            }
        }
        if (!hasNonZero) {
            fail("Keystream should not be all zeros for non-zero seed");
        } else {
            pass("Keystream not all zeros for non-zero seed");
        }

        // 4. Zero seed rejected
        try {
            new LFSR16(0);
            fail("LFSR16(0) should throw IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            pass("LFSR16(0) throws IllegalArgumentException");
        }

        // 5. Encrypt empty array
        StreamGenerator gen = new LFSR16(DEMO_SEED);
        StreamCipher c = new StreamCipher(gen);
        byte[] empty = new byte[0];
        byte[] encEmpty = c.encrypt(empty);
        if (encEmpty.length != 0) {
            fail("Encrypt empty: expected length 0, got " + encEmpty.length);
        } else {
            pass("Encrypt empty array returns empty array");
        }
    }

    private static void assertArraysEqual(String message, byte[] expected, byte[] actual) {
        if (!Arrays.equals(expected, actual)) {
            fail(message + ": expected " + bytesToHex(expected) + ", got " + bytesToHex(actual));
        }
    }

    private static void pass(String testName) {
        testsRun++;
        testsPassed++;
        System.out.println("  [PASS] " + testName);
    }

    private static void fail(String message) {
        testsRun++;
        System.out.println("  [FAIL] " + message);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }
}
