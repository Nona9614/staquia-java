package nona.staquia;

import java.util.List;

/** The two forgers a {@link Staquia} delegates to: without noise, and with the random digits at the end. */
final class Forgers {
    private Forgers() {
    }

    /** {@return the forger of a system: deterministic, or with noise} */
    static Forger of(ComplexSystem system, boolean deterministic) {
        return deterministic ? new Deterministic(system) : new Noisy(system);
    }

    static int[] digits(List<Integer> digits) {
        return digits.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Creates the new positions without noise: the same neighbors always give the same position. */
    record Deterministic(ComplexSystem system) implements Forger {
        @Override
        public Result<Position, PositionError> start() {
            return Forging.start(system);
        }

        @Override
        public Result<Position, PositionError> next(Position reference) {
            return Forging.next(system, reference);
        }

        @Override
        public Result<Position, PositionError> previous(Position reference) {
            return Forging.previous(system, reference);
        }

        @Override
        public Result<Position, PositionError> core(Position before, Position after) {
            return Forging.core(system, before, after);
        }

        @Override
        public Result<Position, PositionError> forge(String text) {
            return Forging.forge(system, text);
        }

        @Override
        public Result<Position, PositionError> fromDigits(List<Integer> digits) {
            return Forging.fromDigits(system, digits(digits));
        }
    }

    /**
     * Creates the new positions with random digits at their end, so two clients writing into the same gap at the same
     * time get different positions. Reading positions ({@code forge}, {@code fromDigits}) adds no noise.
     */
    record Noisy(ComplexSystem system) implements Forger {
        @Override
        public Result<Position, PositionError> start() {
            return Jitter.stacked(system, Forging.start(system));
        }

        @Override
        public Result<Position, PositionError> next(Position reference) {
            return Jitter.stacked(system, Forging.next(system, reference));
        }

        @Override
        public Result<Position, PositionError> previous(Position reference) {
            return Jitter.stacked(system, Forging.previous(system, reference));
        }

        @Override
        public Result<Position, PositionError> core(Position before, Position after) {
            var noisy = Jitter.between(system, before, after);
            // Not even one random digit fits: the deterministic position, as a collision risk
            return noisy != null ? noisy : Jitter.asCollisionRisk(Forging.core(system, before, after), 0);
        }

        @Override
        public Result<Position, PositionError> forge(String text) {
            return Forging.forge(system, text);
        }

        @Override
        public Result<Position, PositionError> fromDigits(List<Integer> digits) {
            return Forging.fromDigits(system, digits(digits));
        }
    }
}
