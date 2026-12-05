package nona.staquia;

import java.util.Map;
import java.util.TreeMap;

/**
 * Numbers written with the alphabet: {@code !} is {@code 0}, {@code a} is {@code 1} and {@code z} is {@code 26} (a base
 * 27 system). The Java version of the JavaScript {@code AlphabeticalDigits} mock and the test support of the other
 * languages.
 */
final class AlphabetDigits {
    static final int BASE = 27;

    private AlphabetDigits() {
    }

    /** {@return the digits of these letters, in the same order} */
    static int[] codes(String letters) {
        return letters.chars().map(letter -> letter == '!' ? 0 : letter - 96).toArray();
    }

    /** {@return the number written with these letters, the most significant first} */
    static Digits alpha(String letters) {
        return FixedDigits.of(codes(letters));
    }

    /** {@return the letters of a number from its upper to its lower bound} */
    static String text(Digits number) {
        var letters = new StringBuilder();
        for (var i = number.upper(); i >= number.lower(); i--) {
            letters.append(letter(number.get(i)));
        }
        return letters.toString();
    }

    /** {@return the letter of a digit} */
    static char letter(int digit) {
        return digit == 0 ? '!' : (char) (digit + 96);
    }

    /** {@return the number with these digits by index, its bounds are the lowest and the highest index} */
    static Digits fromMap(Map<Integer, Integer> digits) {
        var number = new FixedDigits();
        digits.forEach(number::set);
        number.lower(digits.keySet().stream().mapToInt(Integer::intValue).min().orElseThrow());
        number.upper(digits.keySet().stream().mapToInt(Integer::intValue).max().orElseThrow());
        return number;
    }

    /** {@return the digits of a number by index, from its lower to its upper bound} */
    static Map<Integer, Integer> toMap(Digits number) {
        var map = new TreeMap<Integer, Integer>();
        for (var i = number.lower(); i <= number.upper(); i++) {
            map.put(i, number.get(i));
        }
        return map;
    }
}
