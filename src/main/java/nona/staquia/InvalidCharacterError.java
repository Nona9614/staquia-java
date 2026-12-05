package nona.staquia;

/**
 * The string has a character that is not a digit of the system. Check positions coming from outside (an API, a form)
 * with {@link Staquia#forge(String)} before storing them.
 *
 * @param text   the string
 * @param index  the index of the first invalid character, in UTF-16 units like JavaScript (the same as the character
 *               index for every valid position)
 * @param digits the digits of the system, in words
 */
public record InvalidCharacterError(String text, int index, String digits) implements PositionError {

    /** {@return always {@code null}: the string has no position} */
    @Override
    public Position position() {
        return null;
    }

    /** {@return the invalid character} */
    public char character() {
        return text.charAt(index);
    }

    @Override
    public String message() {
        return "The character '" + character() + "' at index " + index + " of \"" + text
                + "\" is not a digit of the system (" + digits + ").";
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message();
    }
}
