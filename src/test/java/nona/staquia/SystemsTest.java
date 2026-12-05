package nona.staquia;

import static nona.staquia.Systems.ALPHABET_CHARACTERS;
import static nona.staquia.Systems.DIGIT_CHARACTERS;
import static nona.staquia.Systems.assertError;
import static nona.staquia.Systems.assertSystem;
import static nona.staquia.Systems.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Other systems and the overflow and threshold checks: the port of the JavaScript system specs. */
class SystemsTest {

    @Test
    @DisplayName("staquia_systems_independent: Should print each system positions with its own characters")
    void independent() {
        var alphabet = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        var digits = Staquia.create('#', '0', '9', 4, 12, 0.15);
        var before = alphabet.start().unwrap().toString();
        assertSystem(alphabet, ALPHABET_CHARACTERS);
        assertSystem(digits, DIGIT_CHARACTERS);
        // Creating more systems after must not change the previous ones
        assertThrows(CreateException.class, () -> Staquia.create('~', 'A', 'Z', 3, 8, 0.15));
        Staquia.defaults();
        assertSystem(alphabet, ALPHABET_CHARACTERS);
        assertSystem(digits, DIGIT_CHARACTERS);
        assertEquals(before, alphabet.start().unwrap().toString());
    }

    @Test
    @DisplayName("staquia_systems_base_untouched: Positions of different systems never affect each other")
    void baseUntouched() {
        var alphabet = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        var digits = Staquia.create('#', '0', '9', 4, 12, 0.15);
        assertEquals(List.of("mmmm!", "4444#"),
                List.of(alphabet.start().unwrap().toString(), digits.start().unwrap().toString()));
    }

    @Test
    @DisplayName("staquia_systems_instance_of: Should create Position values")
    void instanceOf() {
        var position = specSystem().start().unwrap();
        assertEquals("mmmm!", position.toString());
        assertEquals(5, position.length());
        assertEquals(List.of(13, 13, 13, 13), position.n());
        assertEquals(List.of(0), position.z());
        assertEquals(List.of(13, 13, 13, 13, 0), position.digits());
    }

    @Test
    @DisplayName("staquia_systems_same_configuration: Should accept positions from another system with the same configuration")
    void sameConfiguration() {
        var first = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        var second = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        var start = first.start().unwrap();
        assertEquals("mmmn!", second.next(start).unwrap().toString());
        assertEquals("mmml!", second.previous(start).unwrap().toString());
        assertTrue(second.core(start, second.next(start).unwrap()).isOk());
        assertEquals(first, second);
    }

    @Test
    @DisplayName("staquia_systems_mismatch: Should reject positions from a system with a different configuration")
    void mismatch() {
        var alphabet = Staquia.create('!', 'a', 'z', 4, 12, 0.15);
        var digits = Staquia.create('#', '0', '9', 4, 12, 0.15);
        var longer = Staquia.create('!', 'a', 'z', 5, 12, 0.15);
        var own = alphabet.start().unwrap();
        var foreign = digits.start().unwrap();
        assertError(SystemMismatchError.class, alphabet.next(foreign));
        assertError(SystemMismatchError.class, alphabet.previous(foreign));
        assertError(SystemMismatchError.class, alphabet.core(own, foreign));
        assertError(SystemMismatchError.class, alphabet.core(foreign, own));
        // The same characters with a different n length give the digits another meaning
        assertError(SystemMismatchError.class, longer.next(own));
        assertFalse(alphabet.owns(foreign));
    }

    @ParameterizedTest(name = "staquia_sync_checks_agree_with_errors: Should agree with the errors returned by forge at every length boundary ({0})")
    @ValueSource(ints = {13, 14, 15, 16, 17})
    void syncChecksAgreeWithErrors(int length) {
        var sut = specSystem();
        var text = "mmmm" + "a".repeat(length - 4);
        var result = sut.forge(text);
        if (result.isOk()) {
            assertFalse(sut.hasOverflow(result.value()));
            assertFalse(sut.isThresholdReached(result.value()));
        } else if (result.error() instanceof ThresholdReachedError warning) {
            assertFalse(sut.hasOverflow(warning.position()));
            assertTrue(sut.isThresholdReached(warning.position()));
        } else if (result.error() instanceof SystemOverflowError overflow) {
            assertEquals(length, overflow.length());
            assertEquals(16, overflow.limit());
            assertEquals(text, overflow.position().toString());
            assertTrue(sut.hasOverflow(overflow.position()));
        } else {
            fail("Unexpected result.");
        }
    }

    @Test
    @DisplayName("staquia_sync_checks_measure_like_creation: Should measure the length like the functions that create the positions")
    void syncChecksMeasureLikeCreation() {
        // lmax = 6 and lthreshold = 6: "mmmmm!" is created as 5 digits, the zero that completes it doesn't count
        var tight = Staquia.create('!', 'a', 'z', 5, 1, 0.0);
        var start = tight.start().unwrap();
        assertEquals("mmmmm!", start.toString());
        assertFalse(tight.isThresholdReached(start));
        assertFalse(tight.hasOverflow(start));
        // lthreshold = 3: "ab" has 2 characters, below the threshold
        var half = Staquia.create('!', 'a', 'z', 5, 1, 0.5);
        var shortPosition = half.forge("ab").unwrap();
        assertEquals("ab!!!!", shortPosition.toString());
        assertFalse(half.isThresholdReached(shortPosition));
        // The start position (5 digits) reaches it, and the check agrees with the error
        var error = assertInstanceOf(ThresholdReachedError.class, half.start().error());
        assertTrue(half.isThresholdReached(error.position()));
    }
}
