package nona.staquia;

/**
 * Turns the random digits at the end of new positions off and on. A system is immutable, so both return a system
 * (itself when nothing changes). {@link Staquia} implements it.
 *
 * @param <S> the type of the system returned
 */
public interface ConfigurableNoise<S> {

    /** {@return whether the system creates its positions without the random digits} */
    boolean isDeterministic();

    /** {@return the same system creating its positions without the random digits} */
    S deterministic();

    /** {@return the same system with its noise turned back on}, after {@link #deterministic()}. */
    S noisy();
}
