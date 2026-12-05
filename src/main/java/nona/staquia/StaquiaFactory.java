package nona.staquia;

import java.util.Objects;

/** How {@link Staquia}'s factories build a system: validating the configuration and wrapping its error. */
final class StaquiaFactory {
    private StaquiaFactory() {
    }

    /** {@return the system of a verified signature, or the rule its lengths, threshold or noise break} */
    static Result<Staquia, CreateError> build(Signature signature, int lz, double threshold, Noise noise) {
        Objects.requireNonNull(noise, "noise");
        return ConfiguredSystem.tryCreate(signature, lz, threshold, noise)
                .match(system -> Result.ok(new Staquia(system, noise == Noise.OFF)), Result::err);
    }

    /** {@return the system, or throws the {@link CreateException} of its error} */
    static Staquia orThrow(Result<Staquia, CreateError> result) {
        if (result instanceof Result.Ok<Staquia, CreateError> ok) {
            return ok.value();
        }
        throw new CreateException(result.error());
    }
}
