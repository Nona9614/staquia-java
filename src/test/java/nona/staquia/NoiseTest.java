package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The noisy positions of a system: levels, seeds and switching the noise. The port of the JavaScript
 * {@code noise.spec.ts} through the Rust, Python and C# tests.
 */
class NoiseTest {

    private static Staquia alphabet(Noise noise) {
        return Staquia.alphabet(noise);
    }

    private static List<String> texts(Position... positions) {
        return Stream.of(positions).map(Position::toString).toList();
    }

    @Test
    @DisplayName("noise_off: Should create the same positions as before without noise")
    void off() {
        var system = alphabet(Noise.OFF);
        var start = system.start().unwrap();
        var following = system.next(start).unwrap();
        assertEquals(List.of("mmmmm!", "mmmmn!", "mmmmmn"), texts(start, following, system.core(start, following).unwrap()));
        assertTrue(system.isDeterministic());
    }

    @Test
    @DisplayName("noise_stack: Should end the stacked positions with the random digits")
    void stack() {
        // SplitMix64 from the seed 0 draws 0.8833..., 0.4315... and 0.0264...: the last random digit is 1 + floor(x * 26)
        Staquia.noiseSeed(0);
        var low = alphabet(Noise.LOW);
        var start = low.start().unwrap();
        assertEquals("mmmmmw", start.toString());
        assertEquals("mmmmnl", low.next(start).unwrap().toString());
        assertEquals("mmmmla", low.previous(start).unwrap().toString());
        // The first random digit is floor(x * 27) and can be the zero, only the last one can't
        Staquia.noiseSeed(0);
        assertEquals("mmmmmwl", alphabet(Noise.HIGH).start().unwrap().toString());
    }

    private static List<String> seededPositions() {
        var system = alphabet(Noise.HIGH);
        var start = system.start().unwrap();
        var following = system.next(start).unwrap();
        return texts(start, following, system.core(start, following).unwrap());
    }

    @Test
    @DisplayName("noise_seed_repeats: Should repeat the same positions with the same seed")
    void seedRepeats() {
        Staquia.noiseSeed(42);
        var first = seededPositions();
        Staquia.noiseSeed(42);
        assertEquals(first, seededPositions());
        Staquia.noiseSeed(43);
        assertNotEquals(first, seededPositions());
    }

    @Test
    @DisplayName("noise_threads_differ: Should give every thread its own seed")
    void threadsDiffer() throws InterruptedException {
        var draws = new java.util.concurrent.CopyOnWriteArrayList<List<String>>();
        for (var i = 0; i < 2; i++) {
            var thread = new Thread(() -> {
                var system = alphabet(Noise.HIGH);
                draws.add(IntStream.range(0, 8).mapToObj(n -> system.start().unwrap().toString()).toList());
            });
            thread.start();
            thread.join();
        }
        assertNotEquals(draws.get(0), draws.get(1));
    }

    @Test
    @DisplayName("noise_keeps_n: Should only add the random digits to Z: N is the exact one")
    void keepsN() {
        var exact = alphabet(Noise.OFF);
        Staquia.noiseSeed(12);
        var noisy = alphabet(Noise.HIGH);
        var reference = exact.start().unwrap();
        for (var i = 0; i < 20; i++) {
            var position = noisy.next(reference).unwrap().toString();
            var expected = exact.next(reference).unwrap();
            assertTrue(position.startsWith(expected.toString().substring(0, 5)));
            assertEquals(7, position.length());
            reference = expected;
        }
    }

    @Test
    @DisplayName("noise_switch: Should switch the noise off and on again, without changing the system")
    void switchNoise() {
        Staquia.noiseSeed(0);
        var system = alphabet(Noise.HIGH);
        var exact = system.deterministic();
        assertEquals("mmmmm!", exact.start().unwrap().toString());
        assertTrue(exact.isDeterministic());
        assertFalse(system.isDeterministic());
        assertEquals(system, exact);
        assertEquals("mmmmmwl", exact.noisy().start().unwrap().toString());
        // Without noise, noisy changes nothing
        var off = alphabet(Noise.OFF);
        assertSame(off, off.noisy());
        assertSame(exact, exact.deterministic());
    }

    @Test
    @DisplayName("collision_risk: Should return the position as a collision risk when the random digits don't fit whole")
    void collisionRisk() {
        // ln = 2, lz = 4 with high noise: lu = 2, the random digits stop fitting whole when a gap is narrowed enough
        Staquia.noiseSeed(7);
        var system = Staquia.create('!', 'a', 'z', 2, 4, 0, Noise.HIGH);
        var left = system.start().unwrap();
        var right = system.next(left).unwrap();
        CollisionRiskError risk = null;
        for (var i = 0; i < 50 && risk == null; i++) {
            var result = system.core(left, right);
            if (result.isOk()) {
                right = result.value();
            } else if (result.error() instanceof CollisionRiskError collision) {
                risk = collision;
            } else if (result.error().position() != null) {
                right = result.error().position();
            }
        }
        assertNotNull(risk);
        assertTrue(risk.isWarning());
        assertTrue(risk.random() >= 0 && risk.random() <= 1);
        assertTrue(system.isCollisionRisk(risk.position()) || risk.random() == 0);
        assertFalse(system.deterministic().isCollisionRisk(left));
    }

    @Test
    @DisplayName("noise_seed_unsigned: Should read a seed above Long.MAX_VALUE as its unsigned 64 bits")
    void seedUnsigned() {
        Staquia.noiseSeed(Long.parseUnsignedLong("18446744073709551615"));
        var first = alphabet(Noise.HIGH).start().unwrap().toString();
        Staquia.noiseSeed(-1L);
        assertEquals(first, alphabet(Noise.HIGH).start().unwrap().toString());
    }
}
