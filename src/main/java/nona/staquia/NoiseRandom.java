package nona.staquia;

import java.security.SecureRandom;

/**
 * The random source of the noise: SplitMix64, the same generator as the other languages. Every thread has its own
 * state, seeded from the operating system the first time it draws a digit, so you never need to seed it; the same seed
 * gives the same positions in every language.
 */
final class NoiseRandom {
    private static final long GAMMA = 0x9E3779B97F4A7C15L;
    private static final long MIX1 = 0xBF58476D1CE4E5B9L;
    private static final long MIX2 = 0x94D049BB133111EBL;
    private static final double TWO_TO_53 = 9007199254740992.0;

    /** The state of each thread: {@code null} until it is seeded. */
    private static final ThreadLocal<long[]> STATE = new ThreadLocal<>();

    private NoiseRandom() {
    }

    /** Seeds the noise of the current thread (the 64 bits of an unsigned seed). */
    static void seed(long seed) {
        STATE.set(new long[] {seed});
    }

    /** Seeds the noise of the current thread with a new seed from the operating system. */
    static void seed() {
        seed(new SecureRandom().nextLong());
    }

    /** {@return the next number of the current thread, from 0 (included) to 1 (excluded)} */
    static double next() {
        var state = STATE.get();
        if (state == null) {
            seed();
            state = STATE.get();
        }
        state[0] += GAMMA;
        var z = state[0];
        z = (z ^ (z >>> 30)) * MIX1;
        z = (z ^ (z >>> 27)) * MIX2;
        z ^= z >>> 31;
        return (z >>> 11) / TWO_TO_53;
    }
}
