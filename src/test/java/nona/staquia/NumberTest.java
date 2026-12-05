package nona.staquia;

import static nona.staquia.AlphabetDigits.alpha;
import static nona.staquia.AlphabetDigits.fromMap;
import static nona.staquia.AlphabetDigits.text;
import static nona.staquia.AlphabetDigits.toMap;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The port of the JavaScript {@code number/compare.test.ts} and {@code number/shape.test.ts}. */
class NumberTest {

    @ParameterizedTest(name = "compare {0} {1}")
    @CsvSource({
        "a, b, -1", // left_a_right_b
        "b, a, 1", // left_b_right_a
        "cba, abc, 1", // left_cba_right_abc: the long number is greater
        "xyz, xyy, 1", // left_xyz_right_xyy: repeated digits
        "!!n, !n, 0", // left_00n_right_0n: equal with leading zeroes
        "n, !!!n, 0", // left_n_right_00n: equal with leading zeroes
        "abc, cba, -1", // left_abc_right_cba: the long number is less
        "xyy, xyzr, -1", // left_xyy_right_xyzr: repeated digits
        "n, n, 0", // left_n_right_n
        "xyz, xyz, 0", // left_xyz_right_xyz
        "tr!xu!, tr!kzn, 1", // left_tr0xu0_right_tr0kzn: Should return 'greater'
        "!ufad, ufad, 0", // left_0ufad_right_ufad: Should return 'equal'
        "plkg, plkga, -1", // left_plkg_right_plkga: Should return 'less'
    })
    void compare(String left, String right, int expected) {
        assertEquals(expected, NumberCompare.compare(alpha(left), alpha(right)));
    }

    @Test
    @DisplayName("clone: Should clone all the digits")
    void cloneDigits() {
        var sut = fromMap(Map.of(0, 1, 1, 1, 2, 1));
        var copy = sut.copy();
        assertEquals("0,2", sut.lower() + "," + sut.upper());
        assertEquals("0,2", copy.lower() + "," + copy.upper());
        assertEquals(Map.of(0, 1, 1, 1, 2, 1), toMap(copy));
        copy.set(0, 5);
        assertEquals(1, sut.get(0));
    }

    @Test
    @DisplayName("pop: Should go pop the last digit")
    void pop() {
        var sut = fromMap(Map.of(0, 1, 1, 1, 2, 1));
        NumberShape.pop(sut);
        assertEquals("0,1", sut.lower() + "," + sut.upper());
        assertArrayEquals(new int[] {1, 1, 0}, new int[] {sut.get(0), sut.get(1), sut.get(2)});
    }

    @Test
    @DisplayName("expand: Should extend the number with 2 zeroes to the left")
    void expand() {
        var abz = alpha("abz");
        NumberShape.expand(abz, 2);
        assertEquals("!!abz", text(abz));
    }

    @Test
    @DisplayName("extend: Should extend the number with 2 zeroes to the right")
    void extend() {
        var abz = alpha("abz");
        NumberShape.extend(abz, 2);
        assertEquals("abz!!", text(abz));
    }

    @Test
    @DisplayName("stack: Should stack the passed number to the top of the caller")
    void stack() {
        var number = alpha("zzzz");
        NumberShape.stack(number, alpha("nnnn"));
        assertEquals("nnnnzzzz", text(number));
    }

    @ParameterizedTest(name = "compact_number {0}")
    @CsvSource({
        "!!!z!!!, z!!!", // compact_number_000z000: Should remove all leading zeroes
        "!!!!!!, !", // compact_number_000000: Should remove all leading zeroes
    })
    void compact(String value, String expected) {
        var number = alpha(value);
        NumberShape.compact(number);
        assertEquals(expected, text(number));
    }

    @Test
    @DisplayName("shrink: Should remove the least significant digits")
    void shrink() {
        var sut = fromMap(Map.of(0, 1, 1, 2, 2, 3, 3, 4));
        NumberShape.shrink(sut, 2);
        assertEquals("0,1", sut.lower() + "," + sut.upper());
        assertEquals(Map.of(0, 3, 1, 4), toMap(sut));
    }

    @Test
    @DisplayName("shrink_all: Should keep one digit when shrinking every digit")
    void shrinkAll() {
        var sut = fromMap(Map.of(0, 1, 1, 2));
        NumberShape.shrink(sut, 5);
        assertEquals(0, sut.upper());
        assertEquals(0, sut.get(0));
    }
}
