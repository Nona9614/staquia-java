package nona.staquia;

/** The checks of a position against a system. */
final class Verifier {
    private Verifier() {
    }

    /** {@return whether the position is longer than the maximum length of the system} */
    static boolean hasOverflow(NumberSystem system, Position position) {
        return position.measured() > system.lmax();
    }

    /** {@return whether the position reached the threshold length of the system} */
    static boolean isThresholdReached(NumberSystem system, Position position) {
        return position.measured() >= system.lthreshold();
    }

    /** {@return whether the position was created by a system with the same signature} */
    static boolean owns(NumberSystem system, Position position) {
        return position.signature().equals(system.signature());
    }
}
