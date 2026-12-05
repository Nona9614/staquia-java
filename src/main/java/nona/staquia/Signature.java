package nona.staquia;

/**
 * The meaning of the digits of a system: its characters and the fixed length of {@code N}. Systems with the same
 * signature create compatible positions. The functions that read it are in {@link Lexicon}.
 *
 * @param zero       the character of the zero digit
 * @param first      the character of the digit {@code 1}
 * @param last       the character of the last digit, {@code base - 1}
 * @param ln         the fixed length of {@code N}
 * @param characters the zero followed by every digit when the digits are not a range (a set), sorted by their code;
 *                   {@code null} for a range. A set that is a range is always stored as a range.
 */
record Signature(char zero, char first, char last, int ln, String characters) {
}
