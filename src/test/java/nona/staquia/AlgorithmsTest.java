package nona.staquia;

import static nona.staquia.AlphabetDigits.BASE;
import static nona.staquia.AlphabetDigits.alpha;
import static nona.staquia.AlphabetDigits.text;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The port of the JavaScript algorithm tests (28), with the names of the Rust tests. */
class AlgorithmsTest {

    private static void assertNumber(Digits result, int lower, int upper, String expected) {
        assertEquals(lower + "," + upper + "," + expected, result.lower() + "," + result.upper() + "," + text(result));
    }

    @Test
    @DisplayName("after: Should go one value after: the last digit carries to a new one")
    void after() {
        var result = Sums.after(BASE, alpha("z"), false);
        assertEquals(1, result.upper());
        assertEquals("a!", text(result));
    }

    @ParameterizedTest(name = "after_number {0}")
    @CsvSource({
        "aaa, 2, aab", // number_aaa: Should go from 'aaa' to 'aab'
        "az, 1, b!", // number_az: Should go (base * n + 1) place after
        "azzz, 3, b!!!", // number_azzz: Should resolve multiple overflows
    })
    void afterNumber(String value, int upper, String expected) {
        assertNumber(Sums.after(BASE, alpha(value), false), 0, upper, expected);
    }

    @ParameterizedTest(name = "before_number {0}")
    @CsvSource({
        "z, 0, y", // number_z: Should go one value before
        "z!, 1, yz", // number_z0: Should go (base * n - 1) place before when starts with 'zero'
    })
    void beforeNumber(String value, int upper, String expected) {
        assertNumber(Sums.before(BASE, alpha(value), false), 0, upper, expected);
    }

    @ParameterizedTest(name = "between {0} {1} round={2}")
    @CsvSource({
        "yz, za, false, 0, 1, z!", // yz_za: Should resolve overflow after substraction
        "akz, abyn, false, 0, 3, !ort", // akz_abyn: Should resolve hidden leading zero
        "!!abz, abzaa, false, 0, 4, !o!b!", // 00abz_abzaa: Should consider leading zeroes
        "abyzz, abz, true, 0, 4, !o!am", // abyzz_abz_round: Should resolve a coersive no room
        "r, ri, false, -1, 1, imm", // r_ri: Should resolve hidden leading zero
        "a, z, false, -1, 0, mm", // a_z: Should get the exact middle point
        "a, z, true, 0, 0, n", // a_z_round: Should get the middle value rounded
        "a, c, true, 0, 0, b", // a_c_round: Should get the middle value rounded
    })
    void between(String left, String right, boolean roundUp, int lower, int upper, String expected) {
        assertNumber(Halves.between(BASE, alpha(left), alpha(right), roundUp), lower, upper, expected);
    }

    @ParameterizedTest(name = "diverge {0} {1}")
    @CsvSource({
        "!xca, !xaa, 0, 2, !xb", // 0xca_0xaa: Should handle complex numbers
        "yz, zzzy, 0, 1, zl", // yz_zzzy: Should avoid overlap in the limit of the system
        "a, zz, 0, 0, n", // a_zz: Should get the middle character ignoring the offset
        "!!a, !!z, 0, 2, !!n", // 00a_00z: Should ignore and concat again leading zeroes
        "az, b!, -1, 1, azm", // az_b0: Should extend itself when there is no room
        "ng, n, 0, 1, nd", // ng_n: Should order the values before evaluation
        "abba, abccc, 0, 3, abbo", // abba_abccc: Should ignore repeated values
        "nnnn, nnno, -1, 3, nnnnm", // nnnn_nnno: Should extend because zero space
        "!, z, 0, 0, m", // 0_z: Should get the value before the middle value
        "a, z, 0, 0, n", // a_z: Should get the middle value from the system
    })
    void diverge(String left, String right, int lower, int upper, String expected) {
        assertNumber(Halves.diverge(BASE, alpha(left), alpha(right)), lower, upper, expected);
    }

    @ParameterizedTest(name = "clean {1}")
    @CsvSource({
        "yz, zlzz, zzzy, 1, zl", // yz_zlzz_zzzy: Should clean the extra 'zz' values
        "!xaa, !xba, !xca, 2, !xb", // 0xaa_0xba_0xca: Should clean the extra 'A' values
        "az, azm, b!, 2, azm", // az_azm_b0: Should not clean the value as there is no space
    })
    void clean(String before, String value, String after, int upper, String expected) {
        assertNumber(Halves.clean(alpha(value), alpha(before), alpha(after)), 0, upper, expected);
    }

    @Test
    @DisplayName("substract_mmmm_from_mmmn: Should resolve when the left operand is smaller and result in 1")
    void substractMmmmFromMmmn() {
        var difference = Sums.substract(BASE, alpha("mmmm"), alpha("mmmn"));
        assertTrue(difference.negative());
        assertNumber(difference.value(), 0, 0, "a");
    }
}
