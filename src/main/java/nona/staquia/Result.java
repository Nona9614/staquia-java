package nona.staquia;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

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
 * <p>The helpers follow {@link Optional}: {@link #map map} and {@link #mapErr mapErr} change the value or the error,
 * {@link #flatMap flatMap} chains an operation that can fail and {@link #or or} recovers from an error,
 * {@link #orElse orElse} and {@link #orElseGet orElseGet} give a fallback instead of throwing, {@link #isOkAnd isOkAnd}
 * and {@link #isErrAnd isErrAnd} test a condition, {@link #peek peek} and {@link #peekErr peekErr} read the value or
 * the error. Each one runs on its own case and passes the other one along.</p>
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

    /**
     * Changes the value of an Ok; an Err is passed along.
     * <pre>{@code var text = system.next(position).map(Position::toString); }</pre>
     *
     * @param mapper makes the new value
     * @param <U>    the new value
     * @return the result with the new value
     */
    default <U> Result<U, E> map(Function<? super T, ? extends U> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return this instanceof Ok<T, E> ok ? new Ok<>(mapper.apply(ok.value())) : new Err<>(error());
    }

    /**
     * Changes the error of an Err, like into an error of your app; an Ok is passed along.
     *
     * @param mapper makes the new error
     * @param <F>    the new error
     * @return the result with the new error
     */
    default <F> Result<T, F> mapErr(Function<? super E, ? extends F> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return this instanceof Ok<T, E> ok ? new Ok<>(ok.value()) : new Err<>(mapper.apply(error()));
    }

    /**
     * Calls the next operation that can fail with the value of an Ok; an Err is passed along and {@code next} is not
     * called (Rust's {@code and_then}).
     * <pre>{@code var second = system.start().flatMap(system::next); // stops at the first error }</pre>
     *
     * @param next the next operation
     * @param <U>  the value of the next operation
     * @return the result of the next operation, or the error
     */
    @SuppressWarnings("unchecked")
    default <U> Result<U, E> flatMap(Function<? super T, ? extends Result<? extends U, E>> next) {
        Objects.requireNonNull(next, "next");
        return this instanceof Ok<T, E> ok
            ? (Result<U, E>) Objects.requireNonNull(next.apply(ok.value()), "result")
            : new Err<>(error());
    }

    /**
     * Recovers from the error of an Err with an operation that can fail, like {@link Optional#or}; an Ok is passed
     * along and {@code recover} is not called (Rust's {@code or_else}).
     *
     * @param recover the operation that recovers
     * @param <F>     the error of the recovery
     * @return the value, or the result of the recovery
     */
    @SuppressWarnings("unchecked")
    default <F> Result<T, F> or(Function<? super E, ? extends Result<? extends T, F>> recover) {
        Objects.requireNonNull(recover, "recover");
        return this instanceof Ok<T, E> ok
            ? new Ok<>(ok.value())
            : (Result<T, F>) Objects.requireNonNull(recover.apply(error()), "result");
    }

    /**
     * {@return the value of an Ok, or the fallback {@code other}, without throwing (Rust's {@code unwrap_or})}
     */
    default T orElse(T other) {
        return this instanceof Ok<T, E> ok ? ok.value() : other;
    }

    /**
     * {@return the value of an Ok, or what {@code fallback} makes from the error (Rust's {@code unwrap_or_else})}
     */
    default T orElseGet(Function<? super E, ? extends T> fallback) {
        Objects.requireNonNull(fallback, "fallback");
        return this instanceof Ok<T, E> ok ? ok.value() : fallback.apply(error());
    }

    /**
     * {@return whether the result is an Ok and {@code predicate} is true for its value}
     */
    default boolean isOkAnd(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return this instanceof Ok<T, E> ok && predicate.test(ok.value());
    }

    /**
     * {@return whether the result is an Err and {@code predicate} is true for its error}
     * <pre>{@code if (system.next(position).isErrAnd(SystemOverflowError.class::isInstance)) repair(); }</pre>
     */
    default boolean isErrAnd(Predicate<? super E> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return this instanceof Err<T, E> err && predicate.test(err.error());
    }

    /**
     * Calls {@code action} with the value of an Ok, like to log it (Rust's {@code inspect}).
     *
     * @param action reads the value
     * @return the same result
     */
    default Result<T, E> peek(Consumer<? super T> action) {
        Objects.requireNonNull(action, "action");
        if (this instanceof Ok<T, E> ok) {
            action.accept(ok.value());
        }
        return this;
    }

    /**
     * Calls {@code action} with the error of an Err, like to log it (Rust's {@code inspect_err}).
     *
     * @param action reads the error
     * @return the same result
     */
    default Result<T, E> peekErr(Consumer<? super E> action) {
        Objects.requireNonNull(action, "action");
        if (this instanceof Err<T, E> err) {
            action.accept(err.error());
        }
        return this;
    }
}
