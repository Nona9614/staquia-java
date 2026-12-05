package nona.staquia;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Reads a list of positioned items in order, without changing it. {@link LexicalList} implements it.
 *
 * @param <I> the type of the ids
 * @param <T> the type of the values
 */
public interface ListReader<I, T> extends Iterable<LexicalItem<I, T>> {

    /** {@return the number of items} */
    int size();

    /** {@return whether the list has no items} */
    boolean isEmpty();

    /**
     * {@return the item at this index}: it walks the list from the nearest end, {@code O(n)}.
     *
     * @param index from {@code 0} to {@code size() - 1}
     * @throws IndexOutOfBoundsException the index is outside the list
     */
    LexicalItem<I, T> get(int index);

    /** {@return the first item, empty when the list is empty} */
    Optional<LexicalItem<I, T>> first();

    /** {@return the last item, empty when the list is empty} */
    Optional<LexicalItem<I, T>> last();

    /** {@return the selected item, if any} */
    Optional<LexicalItem<I, T>> selected();

    /**
     * {@return the item with this id, empty when there is none}: {@code O(1)}.
     *
     * @param id the id
     */
    Optional<LexicalItem<I, T>> find(I id);

    /**
     * {@return whether an item has this id}
     *
     * @param id the id
     */
    boolean contains(I id);

    /**
     * Selects the item with this id; an id that is not in the list deselects.
     *
     * @param id the id
     * @return whether an item is selected
     */
    boolean select(I id);

    /** Clears the selection. */
    void deselect();

    /** {@return the items from the last to the first} */
    Iterable<LexicalItem<I, T>> reversed();

    /** {@return the items in order, as a stream} */
    Stream<LexicalItem<I, T>> stream();
}
