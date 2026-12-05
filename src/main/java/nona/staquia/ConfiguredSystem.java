package nona.staquia;

/**
 * The characters, lengths and noise of a system, with the lengths derived from them. Built only by
 * {@link #tryCreate}, which checks the configuration, so every system that exists is valid. Immutable: it keeps the
 * state only, the functions that use it are in the aggregates.
 */
final class ConfiguredSystem implements ComplexSystem {
    private final Signature signature;
    private final int lz;
    private final double factor;
    private final Noise noise;
    private final int lthreshold;
    private final int base;

    private ConfiguredSystem(Signature signature, int lz, double factor, Noise noise) {
        this.signature = signature;
        this.lz = lz;
        this.factor = factor;
        this.noise = noise;
        this.lthreshold = Definition.thresholdLength(signature.ln(), lz, factor);
        this.base = Lexicon.base(signature);
    }

    /** {@return the system, or the error of a configuration that breaks a rule} */
    static Result<ConfiguredSystem, CreateError> tryCreate(Signature signature, int lz, double threshold, Noise noise) {
        var error = Definition.verifyLengths(signature.ln(), lz, threshold);
        if (error == null) {
            error = Definition.verifyNoise(lz, noise);
        }
        return error == null
                ? Result.ok(new ConfiguredSystem(signature, lz, threshold, noise))
                : Result.err(error);
    }

    @Override
    public Signature signature() {
        return signature;
    }

    @Override
    public int base() {
        return base;
    }

    @Override
    public int ln() {
        return signature.ln();
    }

    @Override
    public int lz() {
        return lz;
    }

    @Override
    public int lmax() {
        return signature.ln() + lz;
    }

    @Override
    public double factor() {
        return factor;
    }

    @Override
    public int lthreshold() {
        return lthreshold;
    }

    @Override
    public Noise noise() {
        return noise;
    }

    @Override
    public int lr() {
        return NoiseLevels.digits(noise);
    }

    @Override
    public int lu() {
        return lz - lr();
    }

    @Override
    public Digits after(Digits value, boolean trim) {
        return Sums.after(base, value, trim);
    }

    @Override
    public Digits before(Digits value, boolean trim) {
        return Sums.before(base, value, trim);
    }

    @Override
    public Digits between(Digits before, Digits after, boolean roundUp) {
        return Halves.between(base, before, after, roundUp);
    }

    @Override
    public Digits diverge(Digits first, Digits second) {
        return Halves.diverge(base, first, second);
    }

    @Override
    public Sums.Difference substract(Digits left, Digits right) {
        return Sums.substract(base, left, right);
    }

    @Override
    public Digits sum(Digits left, Digits right) {
        return Sums.sum(base, left, right);
    }

    @Override
    public Digits divide(Digits number, int divisor) {
        return Sums.divide(base, number, divisor);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ConfiguredSystem system && signature.equals(system.signature) && lz == system.lz
                && Double.compare(factor, system.factor) == 0 && noise == system.noise;
    }

    @Override
    public int hashCode() {
        return ((signature.hashCode() * 31 + lz) * 31 + Double.hashCode(factor)) * 31 + noise.hashCode();
    }
}
