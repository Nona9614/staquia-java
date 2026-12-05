package nona.staquia;

/**
 * Adds, moves and removes items, writing the new position into each changed value. {@link LexicalList} implements
 * it.
 *
 * @param <I> the type of the ids
 * @param <T> the type of the values
 */
public interface ListEditor<I, T> {

    /**
     * {@return the item of a value added at the end}
     *
     * @param value the value
     */
    Result<LexicalItem<I, T>, LexicalError> addLast(T value);

    /**
     * {@return the item of a value added at the start}
     *
     * @param value the value
     */
    Result<LexicalItem<I, T>, LexicalError> addFirst(T value);

    /**
     * {@return the value of the removed item}
     *
     * @param id the id
     */
    Result<T, LexicalError> remove(I id);

    /**
     * {@return the item moved between two neighbors}; {@code null} for a neighbor means none (an end).
     *
     * @param id     the id of the item to move
     * @param after  the id of the item that will be before it, or {@code null}
     * @param before the id of the item that will be after it, or {@code null}
     */
    Result<LexicalItem<I, T>, LexicalError> move(I id, I after, I before);

    /**
     * {@return the item moved right after another}, which must be the last one.
     *
     * @param id    the id of the item to move
     * @param after the id of the item that will be before it
     */
    Result<LexicalItem<I, T>, LexicalError> moveAfter(I id, I after);

    /**
     * {@return the item moved right before another}, which must be the first one.
     *
     * @param id     the id of the item to move
     * @param before the id of the item that will be after it
     */
    Result<LexicalItem<I, T>, LexicalError> moveBefore(I id, I before);

    /** {@return the position a value added at the start would get} */
    Result<Position, PositionError> head();

    /** {@return the position a value added at the end would get} */
    Result<Position, PositionError> tail();

    /** Removes every item. */
    void clear();
}
