package nona.staquia;

/** The order of two numbers. */
final class NumberCompare {
    private NumberCompare() {
    }

    /**
     * Compares two numbers aligned by their index {@code 0}, missing digits are zeroes: {@code -1}, {@code 0} or
     * {@code 1}, so leading zeroes don't count ({@code "!!n"} equals {@code "!n"}) and neither do trailing fractional
     * zeroes.
     */
    static int compare(Digits left, Digits right) {
        var minUpper = Math.min(left.upper(), right.upper());
        var maxLower = Math.max(left.lower(), right.lower());
        // The digits above the shorter number, compared with zeroes
        for (var n = Math.max(left.upper(), right.upper()); n > minUpper; n--) {
            var order = Integer.compare(n <= left.upper() ? left.get(n) : 0, n <= right.upper() ? right.get(n) : 0);
            if (order != 0) {
                return order;
            }
        }
        // The digits both numbers have
        for (var n = minUpper; n >= maxLower; n--) {
            var order = Integer.compare(left.get(n), right.get(n));
            if (order != 0) {
                return order;
            }
        }
        // The digits below the shorter number, compared with zeroes
        for (var n = maxLower - 1; n >= Math.min(left.lower(), right.lower()); n--) {
            var order = Integer.compare(n >= left.lower() ? left.get(n) : 0, n >= right.lower() ? right.get(n) : 0);
            if (order != 0) {
                return order;
            }
        }
        return 0;
    }
}
