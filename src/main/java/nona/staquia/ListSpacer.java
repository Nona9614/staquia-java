package nona.staquia;

import java.util.Comparator;
import java.util.List;

/**
 * Gives positions to many items at once: loading, sorting, spacing again and repairing. {@link LexicalList}
 * implements it.
 *
 * @param <I> the type of the ids
 * @param <T> the type of the values
 */
public interface ListSpacer<I, T> {

    /**
     * {@return the affected items} of replacing the items with these values, read in order; {@code untrusted} checks,
     * sorts and fixes their stored positions.
     *
     * @param values    the rows read {@code ORDER BY position}
     * @param untrusted whether to repair them instead of checking them
     */
    Result<List<LexicalItem<I, T>>, LexicalError> load(Iterable<? extends T> values, boolean untrusted);

    /**
     * {@return the affected items} of sorting the items (stable) and giving them new positions.
     *
     * @param comparator the order of the values
     */
    Result<List<LexicalItem<I, T>>, LexicalError> sort(Comparator<? super T> comparator);

    /** {@return the affected items} of spacing every item again, keeping their order. */
    Result<List<LexicalItem<I, T>>, LexicalError> rebalance();

    /**
     * {@return the affected items} of spacing the items around one again, reaching further when they don't fit.
     *
     * @param id    the id of the item
     * @param reach the items on each side to space first
     */
    Result<List<LexicalItem<I, T>>, LexicalError> repair(I id, int reach);
}
