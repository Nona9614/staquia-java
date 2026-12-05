package nona.staquia;

/**
 * A value of a {@link LexicalList} with its position and its neighbors. The list returns it from its operations:
 * {@link #value()} is your object (its position string is always {@link #position()}), {@link #previous()} and
 * {@link #next()} the items around it. Only the list changes it.
 *
 * @param <I> the type of the ids
 * @param <T> the type of the values
 */
public final class LexicalItem<I, T> {
    private final I id;
    private final T value;
    private Position position;
    private LexicalItem<I, T> previous;
    private LexicalItem<I, T> next;

    LexicalItem(I id, T value, Position position) {
        this.id = id;
        this.value = value;
        this.position = position;
    }

    /** {@return the id of the value} */
    public I id() {
        return id;
    }

    /** {@return your object} */
    public T value() {
        return value;
    }

    /** {@return the position of the item} */
    public Position position() {
        return position;
    }

    /** {@return the item before it, {@code null} for the first one} */
    public LexicalItem<I, T> previous() {
        return previous;
    }

    /** {@return the item after it, {@code null} for the last one} */
    public LexicalItem<I, T> next() {
        return next;
    }

    void position(Position position) {
        this.position = position;
    }

    void previous(LexicalItem<I, T> previous) {
        this.previous = previous;
    }

    void next(LexicalItem<I, T> next) {
        this.next = next;
    }

    /** {@return the id and the position, for logs and debugging} */
    @Override
    public String toString() {
        return "LexicalItem[id=" + id + ", position=" + position + "]";
    }
}
