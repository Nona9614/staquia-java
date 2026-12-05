package nona.staquia;

import java.math.BigDecimal;

/** How values are written in the messages, the same as in the other languages. */
final class Texts {
    private Texts() {
    }

    /** A number as JavaScript prints it: {@code 0.15}, {@code 2}, {@code NaN}. */
    static String number(double value) {
        if (Double.isNaN(value)) {
            return "NaN";
        }
        if (Double.isInfinite(value)) {
            return value > 0 ? "Infinity" : "-Infinity";
        }
        var text = new BigDecimal(Double.toString(value)).stripTrailingZeros().toPlainString();
        return text.equals("-0") ? "0" : text;
    }

    /** An id or a string as it reads in Java: strings quoted. */
    static String show(Object value) {
        return value instanceof String text ? "\"" + text + "\"" : String.valueOf(value);
    }
}
