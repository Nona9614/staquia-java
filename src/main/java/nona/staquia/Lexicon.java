package nona.staquia;

/** The characters of a system and their digits, read from its {@link Signature}. */
final class Lexicon {
    /** The replacement character, printed for a digit past the end of a set. */
    private static final char REPLACEMENT = '�';

    /** The code of a character that is not a digit of the system. */
    static final int NOT_A_DIGIT = -1;

    private Lexicon() {
    }

    /** {@return the number of digits, the zero included} */
    static int base(Signature signature) {
        return signature.characters() != null
                ? signature.characters().length()
                : signature.last() - signature.first() + 2;
    }

    /** {@return the character of the middle digit, the one repeated by {@code start}} */
    static char middle(Signature signature) {
        // The middle digit of 1..base - 1 for a set, the same digit the range formula gives
        var characters = signature.characters();
        return characters != null
                ? characters.charAt(characters.length() / 2)
                : (char) ((signature.last() + signature.first()) / 2);
    }

    /** {@return the digit of a character, {@link #NOT_A_DIGIT} if it is not a digit of the system} */
    static int code(Signature signature, char character) {
        var characters = signature.characters();
        if (characters != null) {
            return characters.indexOf(character);
        }
        if (character == signature.zero()) {
            return 0;
        }
        return character >= signature.first() && character <= signature.last()
                ? character - signature.first() + 1
                : NOT_A_DIGIT;
    }

    /** {@return the character of a digit}; a digit past the end of a set gives the replacement character. */
    static char character(Signature signature, int digit) {
        var characters = signature.characters();
        if (characters != null) {
            return digit >= 0 && digit < characters.length() ? characters.charAt(digit) : REPLACEMENT;
        }
        return digit == 0 ? signature.zero() : (char) (signature.first() + digit - 1);
    }

    /** {@return the digits of a system in words, for the error messages} */
    static String describe(Signature signature) {
        return signature.characters() != null
                ? "one of the characters \"" + signature.characters() + "\""
                : "the zero '" + signature.zero() + "' or a character from '" + signature.first() + "' to '"
                        + signature.last() + "'";
    }
}
