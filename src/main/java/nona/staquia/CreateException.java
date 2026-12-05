package nona.staquia;

/**
 * Thrown by {@code Staquia.create} and {@code Staquia.fromCharacters} when the configuration is not valid, like any
 * invalid argument in Java (it is an {@link IllegalArgumentException}). Use {@code Staquia.tryCreate} for a
 * configuration that comes from your settings or your users. The presets without arguments never throw it.
 */
public final class CreateException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    /** Which rule the configuration breaks. */
    private final transient CreateError error;

    /**
     * Creates the exception for a rejected configuration.
     *
     * @param error which rule the configuration breaks
     */
    public CreateException(CreateError error) {
        super(error.message());
        this.error = error;
    }

    /** {@return which rule the configuration breaks, with its message} */
    public CreateError error() {
        return error;
    }
}
