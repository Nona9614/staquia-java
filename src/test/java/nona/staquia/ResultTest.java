package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** The results, the configuration errors and their messages: the same rules and messages as the other languages. */
class ResultTest {

    @Test
    @DisplayName("result_ok: Should give the value of a success")
    void ok() {
        Result<Integer, String> result = Result.ok(5);
        assertTrue(result.isOk());
        assertFalse(result.isErr());
        assertEquals(5, result.value());
        assertEquals(5, result.expect("five"));
        assertEquals(Optional.of(5), result.toOptional());
        assertEquals("ok 5", result.match(v -> "ok " + v, e -> "err " + e));
        assertThrows(IllegalStateException.class, result::error);
        assertEquals("Ok(5)", result.toString());
        assertEquals(Result.ok(5), result);
    }

    @Test
    @DisplayName("result_err: Should throw a StaquiaException only when expect or unwrap is called on an error")
    void err() {
        var result = Staquia.alphabet().forge("abC");
        assertTrue(result.isErr());
        var invalid = assertInstanceOf(InvalidCharacterError.class, result.error());
        assertEquals(2, invalid.index());
        assertEquals('C', invalid.character());
        var expected = assertThrows(StaquiaException.class, () -> result.expect("a valid position"));
        assertTrue(expected.getMessage().startsWith("a valid position: The character 'C' at index 2 of \"abC\""));
        assertSame(invalid, expected.error());
        assertSame(invalid, assertThrows(StaquiaException.class, result::unwrap).error());
        assertThrows(IllegalStateException.class, result::value);
        assertEquals("err", result.match(v -> "ok", e -> "err"));
        assertEquals(Optional.empty(), result.toOptional());
    }

    @Test
    @DisplayName("result_err_needs_error: An Err always has an error")
    void errNeedsError() {
        assertThrows(NullPointerException.class, () -> Result.err(null));
    }

    private static Stream<Arguments> createErrors() {
        return Stream.of(
                Arguments.of('a', '!', 'z', 5, 15, 0.15, Noise.OFF, CreateError.Kind.ORDER,
                        "The characters must be zero < first <= last (got 'a', '!', 'z')."),
                Arguments.of('!', 'a', '\uD800', 5, 15, 0.15, Noise.OFF, CreateError.Kind.CHARACTER,
                        "The character U+D800 can't be used: use characters up to U+FFFF and leave the surrogates (U+D800 to U+DFFF) out of the range."),
                Arguments.of('!', 'a', '', 5, 15, 0.15, Noise.OFF, CreateError.Kind.CHARACTER,
                        "The character U+E000 can't be used: use characters up to U+FFFF and leave the surrogates (U+D800 to U+DFFF) out of the range."),
                Arguments.of('!', 'a', 'z', 0, 15, 0.15, Noise.OFF, CreateError.Kind.LENGTH,
                        "The lengths must be ln >= 1, lz >= 1 and ln + lz <= 32 (got ln = 0, lz = 15)."),
                Arguments.of('!', 'a', 'z', 20, 13, 0.15, Noise.OFF, CreateError.Kind.LENGTH,
                        "The lengths must be ln >= 1, lz >= 1 and ln + lz <= 32 (got ln = 20, lz = 13)."),
                Arguments.of('!', 'a', 'z', 5, 15, 1.5, Noise.OFF, CreateError.Kind.THRESHOLD,
                        "The threshold factor must be from 0 to 1 (got 1.5)."),
                Arguments.of('!', 'a', 'z', 5, 15, Double.NaN, Noise.OFF, CreateError.Kind.THRESHOLD,
                        "The threshold factor must be from 0 to 1 (got NaN)."),
                Arguments.of('!', 'a', 'z', 5, 3, 0.15, Noise.HIGH, CreateError.Kind.NOISE,
                        "The noise 'high' takes 2 digits of lz, which must leave at least 2 for the order: lz >= 4 (got lz = 3)."));
    }

    @ParameterizedTest(name = "create_errors: Should reject a configuration with the same messages as the other languages ({7})")
    @MethodSource("createErrors")
    void createErrors(char zero, char first, char last, int ln, int lz, double threshold, Noise noise,
            CreateError.Kind kind, String message) {
        var result = Staquia.tryCreate(zero, first, last, ln, lz, threshold, noise);
        assertTrue(result.isErr());
        assertEquals(kind, result.error().kind());
        assertEquals(message, result.error().message());
        var thrown = assertThrows(CreateException.class,
                () -> Staquia.create(zero, first, last, ln, lz, threshold, noise));
        assertEquals(message, thrown.getMessage());
        assertEquals(result.error(), thrown.error());
        assertInstanceOf(IllegalArgumentException.class, thrown);
    }

    @Test
    @DisplayName("create_valid: Should create a single digit range, a threshold of 0 or 1 and the longest system")
    void createValid() {
        assertEquals(2, Staquia.tryCreate('!', 'a', 'a', 5, 15, 0.15, Noise.OFF).unwrap().info().base());
        assertEquals(17, Staquia.create('!', 'a', 'z', 5, 15, 0.15).info().thresholdLength());
        assertTrue(Staquia.tryCreate('!', 'a', 'z', 12, 20, 0, Noise.OFF).isOk());
        assertTrue(Staquia.tryCreate('!', 'a', 'z', 5, 4, 1, Noise.HIGH).isOk());
        assertEquals(32, Staquia.LENGTH_LIMIT);
        assertThrows(NullPointerException.class, () -> Staquia.tryCreate('!', 'a', 'z', 5, 4, 1, null));
    }

    @ParameterizedTest(name = "create_set_errors: Should reject character sets with too few, unsorted, repeated or astral characters ({0})")
    @CsvSource(delimiter = '|', value = {
        "''|FEW_CHARACTERS|A character set needs the zero and at least one digit (got 0 characters).",
        "0|FEW_CHARACTERS|A character set needs the zero and at least one digit (got 1 characters).",
        "0bca|UNSORTED|The characters of a set must be sorted by their code without repeating any (the character at index 3 is not greater than the one before it).",
        "0bb|UNSORTED|The characters of a set must be sorted by their code without repeating any (the character at index 2 is not greater than the one before it).",
        "0ab😀|CHARACTER|The character U+1F600 can't be used: use characters up to U+FFFF and leave the surrogates (U+D800 to U+DFFF) out of the range.",
    })
    void createSetErrors(String characters, CreateError.Kind kind, String message) {
        var result = Staquia.tryFromCharacters(characters, 5, 15, 0.15, Noise.OFF);
        assertEquals(kind, result.error().kind());
        assertEquals(message, result.error().message());
        assertThrows(CreateException.class, () -> Staquia.fromCharacters(characters, 5, 15, 0.15));
    }

    @Test
    @DisplayName("errors_match_by_pattern: Errors are records that match in patterns and print their message")
    void errorsMatchByPattern() {
        var system = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        var result = system.next(system.forge("zzzz").unwrap());
        String description;
        if (result.isOk()) {
            description = "ok";
        } else if (result.error() instanceof SystemOverflowError overflow && overflow.direction() == Direction.NEXT) {
            description = "overflow after " + overflow.position();
        } else {
            description = result.error().message();
        }
        assertEquals("overflow after zzzz!", description);
        var error = result.error();
        assertEquals(error.message(), error.toString());
        assertEquals("The position \"zzzz!\" has no next value as its 'n' section is already the last value of the system.",
                error.message());
        assertFalse(error.isWarning());
    }
}
