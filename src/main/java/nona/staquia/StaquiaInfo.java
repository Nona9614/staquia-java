package nona.staquia;

import java.util.Optional;

/**
 * The configuration of a {@link Staquia} system, read with {@link Staquia#info()}: its characters, lengths, threshold
 * and noise, with the lengths derived from them.
 *
 * @param zero            the character of the zero digit
 * @param first           the character of the first digit
 * @param last            the character of the last digit
 * @param characters      the characters of a set, empty for a range (also a set of consecutive characters)
 * @param middle          the character of the middle digit, the one repeated by {@link Staquia#start()}
 * @param base            the number of digits, the zero included
 * @param ln              the fixed length of {@code N}
 * @param lz              the maximum length of {@code Z}
 * @param threshold       the threshold factor, from 0 to 1
 * @param maxLength       the maximum length of a position, {@code ln + lz}: the size of the database column
 * @param thresholdLength the length that reaches the threshold, {@code ceil((1 - threshold) * maxLength)}
 * @param noise           how many random digits end every new position
 */
public record StaquiaInfo(char zero, char first, char last, Optional<String> characters, char middle, int base, int ln,
        int lz, double threshold, int maxLength, int thresholdLength, Noise noise) {

    static StaquiaInfo of(NumberSystem system) {
        var signature = system.signature();
        return new StaquiaInfo(signature.zero(), signature.first(), signature.last(),
                Optional.ofNullable(signature.characters()), Lexicon.middle(signature), system.base(), system.ln(),
                system.lz(), system.factor(), system.lmax(), system.lthreshold(), system.noise());
    }

    /** {@return the configuration, for logs and debugging} */
    @Override
    public String toString() {
        var digits = characters.map(set -> "characters=\"" + set + "\"")
                .orElse("zero='" + zero + "', first='" + first + "', last='" + last + "'");
        return "[" + digits + ", ln=" + ln + ", lz=" + lz + ", threshold=" + Texts.number(threshold) + ", noise="
                + noise + "]";
    }
}
