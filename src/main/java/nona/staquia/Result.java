package nona.staquia;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * The outcome of an operation that can fail: an {@link Ok} with a value, or an {@link Err} with an error. The library
 * returns its errors instead of throwing them, because some are warnings that still carry a valid position
 * ({@link ThresholdReachedError}, {@link CollisionRiskError}).
 *
 * <p>Check {@link #isOk()}, {@link #match match} both cases, or use a pattern:</p>
 * <pre>{@code
 * if (system.next(position) instanceof Result.Ok<Position, PositionError> ok) save(ok.value());
 * }</pre>
 * <p>and handle the error: it tells what failed and how to fix it. {@link #expect(String)} is the quick path for what
 * can only fail by a bug (a configuration written by hand). {@link #unwrap()} throws the error without saying why it
 * was not expected: keep it as a last resort, for scripts and tests.</p>
 *
 * @param <T> the value of a success
 * @param <E> the error of a failure
 */
public sealed interface Result<T, E> permits Result.Ok, Result.Err {

    /**
     * A success with its value.
     *
     * @param value the value
     * @param <T>   the value of a success
     * @param <E>   the error of a failure
     */
    record Ok<T, E>(T value) implements Result<T, E> {
        /** {@return {@code Ok(value)}} */
        @Override
        public String toString() {
            return "Ok(" + value + ")";
        }

        /** {@return never: an Ok has no error} */
        @Override
        public E error() {
            throw new IllegalStateException("The result is Ok, it has no error.");
        }
    }

    /**
     * A failure with its error.
     *
     * @param error the error
     * @param <T>   the value of a success
     * @param <E>   the error of a failure
     */
    record Err<T, E>(E error) implements Result<T, E> {
        /** Checks that the error is not null. */
        public Err {
            Objects.requireNonNull(error, "error");
        }

        /** {@return {@code Err(message)}} */
        @Override
        public String toString() {
            return "Err(" + error + ")";
        }

        /** {@return never: an Err has no value} */
        @Override
        public T value() {
            throw new IllegalStateException("The result has no value, check isOk() first: " + error);
        }
    }

    /**
     * A success with its value.
     *
     * @param value the value
     * @param <T>   the value of a success
     * @param <E>   the error of a failure
     * @return the result
     */
    static <T, E> Result<T, E> ok(T value) {
        return new Ok<>(value);
    }

    /**
     * A failure with its error.
     *
     * @param error the error
     * @param <T>   the value of a success
     * @param <E>   the error of a failure
     * @return the result
     */
    static <T, E> Result<T, E> err(E error) {
        return new Err<>(error);
    }

    /**
     * The value of a success.
     *
     * @return the value
     * @throws IllegalStateException the result is an Err
     */
    T value();

    /**
     * The error of a failure.
     *
     * @return the error
     * @throws IllegalStateException the result is Ok
     */
    E error();

    /** {@return whether the operation succeeded: {@link #value()} can be read} */
    default boolean isOk() {
        return this instanceof Ok;
    }

    /** {@return whether the operation failed: {@link #error()} can be read} */
    default boolean isErr() {
        return this instanceof Err;
    }

    /** {@return the value of a success, empty for a failure (or a null value)} */
    default Optional<T> toOptional() {
        return this instanceof Ok<T, E> ok ? Optional.ofNullable(ok.value()) : Optional.empty();
    }

    /**
     * The value of whichever function matches the result.
     *
     * @param ok  called with the value of a success
     * @param err called with the error of a failure
     * @param <R> the type both functions return
     * @return what the function returned
     */
    default <R> R match(Function<? super T, ? extends R> ok, Function<? super E, ? extends R> err) {
        Objects.requireNonNull(ok, "ok");
        Objects.requireNonNull(err, "err");
        return this instanceof Ok<T, E> success ? ok.apply(success.value()) : err.apply(error());
    }

    /**
     * Returns the value, or throws a {@link StaquiaException} with {@code message} followed by the message of the
     * error, which is kept in {@link StaquiaException#error()}. State why the operation can't fail here: the quick path
     * for what is certain, like a configuration written by hand.
     *
     * @param message why the result must be Ok
     * @return the value
     * @throws StaquiaException the result is an Err
     */
    default T expect(String message) {
        if (this instanceof Ok<T, E> ok) {
            return ok.value();
        }
        throw new StaquiaException(message + ": " + error(), error());
    }

    /**
     * Returns the value, or throws a {@link StaquiaException} with the error, without saying why it was not expected. A
     * last resort for scripts and tests: in an app, handle the error.
     *
     * @return the value
     * @throws StaquiaException the result is an Err
     */
    default T unwrap() {
        if (this instanceof Ok<T, E> ok) {
            return ok.value();
        }
        throw new StaquiaException(String.valueOf(error()), error());
    }
}
