package nona.staquia;

/** The order of two positions, used by {@link Position#compareTo} and the hash of {@link Position}. */
final class Ordinal {
    private Ordinal() {
    }

    /**
     * Compares two positions as numbers: {@code -1}, {@code 0} or {@code 1}. {@code N} is aligned by its least
     * significant digit and {@code Z} by its most significant one, missing digits are zeroes. Positions of the same
     * system compare exactly as their strings.
     */
    static int compare(Position left, Position right) {
        int[] l = left.raw();
        int[] r = right.raw();
        var leftN = left.nLength();
        var rightN = right.nLength();
        var width = Math.max(leftN, rightN);
        for (var i = 0; i < width; i++) {
            var order = Integer.compare(at(l, 0, leftN, i - (width - leftN)), at(r, 0, rightN, i - (width - rightN)));
            if (order != 0) {
                return order;
            }
        }
        var leftZ = l.length - leftN;
        var rightZ = r.length - rightN;
        width = Math.max(leftZ, rightZ);
        for (var i = 0; i < width; i++) {
            var order = Integer.compare(at(l, leftN, leftZ, i), at(r, rightN, rightZ, i));
            if (order != 0) {
                return order;
            }
        }
        return 0;
    }

    /**
     * A hash of {@code N} without its leading zeroes and {@code Z} without its trailing ones, so equal positions have
     * the same hash.
     */
    static int hash(Position position) {
        int[] digits = position.raw();
        var ln = position.nLength();
        var start = 0;
        while (start < ln && digits[start] == 0) {
            start++;
        }
        var end = digits.length;
        while (end > ln && digits[end - 1] == 0) {
            end--;
        }
        var hash = 17;
        for (var i = start; i < ln; i++) {
            hash = hash * 31 + digits[i];
        }
        hash = hash * 31 - 1;
        for (var i = ln; i < end; i++) {
            hash = hash * 31 + digits[i];
        }
        return hash;
    }

    /** The digit {@code index} of the section that starts at {@code offset} and has {@code count} digits, else 0. */
    private static int at(int[] digits, int offset, int count, int index) {
        return index >= 0 && index < count ? digits[offset + index] : 0;
    }
}
