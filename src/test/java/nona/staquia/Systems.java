package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Helpers of the {@code Staquia} tests: the system of the JavaScript specs and the order assertions. Tests unwrap
 * results freely: a failure there is a failed test.
 */
final class Systems {
    static final String ALPHABET_CHARACTERS = "!abcdefghijklmnopqrstuvwxyz";
    static final String DIGIT_CHARACTERS = "#0123456789";

    private Systems() {
    }

    /** {@return ln = 4, lz = 12 -> lmax = 16, threshold 0.15 -> 14} */
    static Staquia specSystem() {
        return Staquia.create('!', 'a', 'z', 4, 12, 0.15);
    }

    static Position forge(String text) {
        return specSystem().forge(text).unwrap();
    }

    /** {@code left} is strictly before {@code right} both as strings (what a database sorts) and as positions. */
    static void assertBefore(Position left, Position right) {
        assertTrue(left.toString().compareTo(right.toString()) < 0, "'" + left + "' must sort before '" + right + "'.");
        assertTrue(left.compareTo(right) < 0);
        assertTrue(right.isAfter(left));
        assertTrue(left.isBefore(right));
    }

    static <E extends PositionError> E assertError(Class<E> type, Result<Position, PositionError> result) {
        assertTrue(result.isErr(), "Expected " + type.getSimpleName() + ", got " + result + ".");
        return assertInstanceOf(type, result.error());
    }

    static void assertInvalid(String text, int index) {
        var error = assertError(InvalidCharacterError.class, specSystem().forge(text));
        assertEquals(index, error.index());
    }

    /** The system positions use only its characters and round-trip through {@code forge}. */
    static void assertSystem(Staquia sut, String characters) {
        var start = sut.start().unwrap();
        var following = sut.next(start).unwrap();
        for (var position : new Position[] {start, following, sut.core(start, following).unwrap()}) {
            var text = position.toString();
            text.chars().forEach(character -> assertTrue(characters.indexOf(character) >= 0,
                    "'" + (char) character + "' is not a character of the system."));
            var forged = sut.forge(text).unwrap();
            assertEquals(text, forged.toString());
            assertEquals(position, forged);
        }
    }
}
