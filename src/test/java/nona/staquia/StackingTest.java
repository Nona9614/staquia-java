package nona.staquia;

import static nona.staquia.Systems.assertBefore;
import static nona.staquia.Systems.assertError;
import static nona.staquia.Systems.forge;
import static nona.staquia.Systems.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** {@code next}, {@code previous} and the edges of {@code N}: the port of the JavaScript stacking specs. */
class StackingTest {

    @Test
    @DisplayName("staquia_next_is_increasing: Should generate strictly increasing positions with next")
    void nextIsIncreasing() {
        var sut = specSystem();
        var position = sut.start().unwrap();
        for (var i = 0; i < 100; i++) {
            var following = sut.next(position).unwrap();
            assertBefore(position, following);
            position = following;
        }
    }

    @Test
    @DisplayName("staquia_previous_is_decreasing: Should generate strictly decreasing positions with previous")
    void previousIsDecreasing() {
        var sut = specSystem();
        var position = sut.start().unwrap();
        for (var i = 0; i < 100; i++) {
            var preceding = sut.previous(position).unwrap();
            assertBefore(preceding, position);
            position = preceding;
        }
    }

    @Test
    @DisplayName("staquia_next_previous_round_trip: Should return to the same position when going next and then previous")
    void nextPreviousRoundTrip() {
        var sut = specSystem();
        var start = sut.start().unwrap();
        assertEquals(start, sut.previous(sut.next(start).unwrap()).unwrap());
        assertEquals(start, sut.next(sut.previous(start).unwrap()).unwrap());
    }

    @ParameterizedTest(name = "staquia_next_keeps_leading_zeroes {0}")
    @CsvSource({"!!!a, !!!b!", "!!ab, !!ac!", "!!!z, !!a!!", "!abc, !abd!"})
    void nextKeepsLeadingZeroes(String text, String expected) {
        assertEquals(expected, specSystem().next(forge(text)).unwrap().toString());
    }

    @ParameterizedTest(name = "staquia_previous_keeps_leading_zeroes {0}")
    @CsvSource({"!!ab, !!aa!", "!!a!, !!!z!", "!!!b, !!!a!", "a!!!, !zzz!"})
    void previousKeepsLeadingZeroes(String text, String expected) {
        assertEquals(expected, specSystem().previous(forge(text)).unwrap().toString());
    }

    @Test
    @DisplayName("staquia_n_edges_reachable: Should reach the last and first values of N without errors")
    void nEdgesReachable() {
        assertEquals("zzzz!", specSystem().next(forge("zzzy")).unwrap().toString());
        assertEquals("!!!!!", specSystem().previous(forge("!!!a")).unwrap().toString());
    }

    @ParameterizedTest(name = "staquia_next_overflow: Should fail with an overflow when going next from the last value of N ({0})")
    @ValueSource(strings = {"zzzz", "zzzzm"})
    void nextOverflow(String text) {
        var error = assertError(SystemOverflowError.class, specSystem().next(forge(text)));
        assertEquals(Direction.NEXT, error.direction());
    }

    @ParameterizedTest(name = "staquia_previous_overflow: Should fail with an overflow when going previous from the first value of N ({0})")
    @ValueSource(strings = {"!!!!", "!!!!a"})
    void previousOverflow(String text) {
        var error = assertError(SystemOverflowError.class, specSystem().previous(forge(text)));
        assertEquals(Direction.PREVIOUS, error.direction());
    }

    @ParameterizedTest(name = "staquia_walk_to_the_edge: Should never wrap around walking next or previous ({0})")
    @CsvSource({
        "zzyr, true, zzzz!", // next_walk_to_end
        "!!ah, false, !!!!!", // previous_walk_to_start
    })
    void walkToTheEdge(String start, boolean forward, String edge) {
        var sut = specSystem();
        var position = forge(start);
        for (var i = 0; i < 100; i++) {
            var result = forward ? sut.next(position) : sut.previous(position);
            if (result.isErr()) {
                assertInstanceOf(SystemOverflowError.class, result.error());
                assertEquals(edge, position.toString());
                return;
            }
            var step = result.value();
            if (forward) {
                assertBefore(position, step);
            } else {
                assertBefore(step, position);
            }
            position = step;
        }
        fail("The edge of N was never reached.");
    }
}
