package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The helpers of a result, named like {@link java.util.Optional}: each runs on its own case only. */
class ResultHelpersTest {

    private static final Result<Integer, String> FIVE = Result.ok(5);
    private static final Result<Integer, String> FAILED = Result.err("failed");

    /** A function that fails the test when the helper calls it on the wrong case. */
    private static <A, B> Function<A, B> never() {
        return ignored -> {
            throw new AssertionError("called on the wrong case");
        };
    }

    @Test
    @DisplayName("result_map: map changes the value of an Ok and mapErr the error of an Err, each passes the other along")
    void map() {
        assertEquals(Result.ok("50"), FIVE.map(v -> String.valueOf(v * 10)));
        assertEquals(Result.err("failed"), FAILED.map(never()));
        assertEquals(Result.err(6), FAILED.mapErr(String::length));
        assertEquals(Result.ok(5), FIVE.mapErr(never()));
    }

    @Test
    @DisplayName("result_chain: flatMap chains an Ok and stops at an Err, or recovers an Err and keeps an Ok")
    void chain() {
        assertEquals(Result.ok(6), FIVE.flatMap(v -> Result.ok(v + 1)));
        assertEquals(Result.err("second"), FIVE.flatMap(v -> Result.err("second")));
        assertEquals(Result.err("failed"), FAILED.flatMap(never()));
        assertEquals(Result.<Integer, Integer>ok(6), FAILED.or(e -> Result.<Integer, Integer>ok(e.length())));
        assertEquals(Result.<Integer, Integer>ok(5), FIVE.<Integer>or(never()));
        var system = Staquia.alphabet(Noise.OFF);
        assertEquals("mmmmn!", system.start().flatMap(system::next).map(Position::toString).orElse(""));
    }

    @Test
    @DisplayName("result_or_else: orElse and orElseGet give the value or the fallback without throwing")
    void orElse() {
        assertEquals(5, FIVE.orElse(0));
        assertEquals(0, FAILED.orElse(0));
        assertEquals(5, FIVE.orElseGet(never()));
        assertEquals(6, FAILED.orElseGet(String::length));
    }

    @Test
    @DisplayName("result_is_and: isOkAnd and isErrAnd test their own case only")
    void isAnd() {
        assertTrue(FIVE.isOkAnd(v -> v == 5));
        assertFalse(FIVE.isOkAnd(v -> v == 6));
        assertFalse(FAILED.isOkAnd(v -> {
            throw new AssertionError("called on the wrong case");
        }));
        assertTrue(FAILED.isErrAnd("failed"::equals));
        assertFalse(FIVE.isErrAnd(e -> {
            throw new AssertionError("called on the wrong case");
        }));
        var system = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        assertTrue(system.next(system.forge("zzzz").unwrap()).isErrAnd(SystemOverflowError.class::isInstance));
    }

    @Test
    @DisplayName("result_peek: peek and peekErr read their own case and return the same result")
    void peek() {
        List<Object> seen = new ArrayList<>();
        assertSame(FIVE, FIVE.peek(seen::add).peekErr(e -> {
            throw new AssertionError("called on the wrong case");
        }));
        assertSame(FAILED, FAILED.peek(v -> {
            throw new AssertionError("called on the wrong case");
        }).peekErr(seen::add));
        assertEquals(List.of(5, "failed"), seen);
    }

    @Test
    @DisplayName("result_helpers_null: The helpers reject a null function")
    void nulls() {
        assertThrows(NullPointerException.class, () -> FIVE.map(null));
        assertThrows(NullPointerException.class, () -> FAILED.or(null));
    }
}
