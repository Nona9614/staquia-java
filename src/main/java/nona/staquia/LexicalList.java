package nona.staquia;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * A list that keeps the order of your values and their positions in sync, as a doubly linked list of items found by
 * their id. Every operation writes the new position into the changed values and returns them: in the usual case only
 * one, the only row to save. Nothing throws: the operations return a {@link Result}, and when one fails neither the
 * list nor your values change.
 *
 * <p>It iterates its {@link LexicalItem}s in order; {@link #get(int)} walks the list ({@code O(n)}), {@link #find} is
 * {@code O(1)}. Not thread-safe, like {@link java.util.ArrayList}.</p>
 *
 * <pre>{@code
 * var list = LexicalList.<Long, TaskRow>of(Staquia.ascii()); // TaskRow implements Positioned<Long>
 * list.load(rows).expect("rows read ORDER BY position");
 * if (list.move(3L, 1L, 2L) instanceof Result.Ok<LexicalItem<Long, TaskRow>, LexicalError> moved) {
 *     repository.save(moved.value().value());
 * }
 * }</pre>
 *
 * @param <I> the type of the ids
 * @param <T> the type of the values
 */
public final class LexicalList<I, T> implements ListReader<I, T>, ListEditor<I, T>, ListSpacer<I, T> {
    /** The items on each side of the repaired one that {@link #repair(Object)} spaces again first. */
    public static final int DEFAULT_REACH = 8;

    final Staquia system;
    final Map<I, LexicalItem<I, T>> items = new HashMap<>();
    final Function<? super T, ? extends I> id;
    final Function<? super T, String> position;
    private final BiConsumer<? super T, String> write;
    LexicalItem<I, T> first;
    LexicalItem<I, T> last;
    LexicalItem<I, T> selected;

    /**
     * A list of any values, with the functions that read their id and position and write the position.
     *
     * @param system      the system that creates the positions
     * @param id          reads the id of a value
     * @param position    reads the stored position of a value (when the list loads the rows)
     * @param setPosition writes a new position into a value
     */
    public LexicalList(Staquia system, Function<? super T, ? extends I> id, Function<? super T, String> position,
            BiConsumer<? super T, String> setPosition) {
        this.system = Objects.requireNonNull(system, "system");
        this.id = Objects.requireNonNull(id, "id");
        this.position = Objects.requireNonNull(position, "position");
        this.write = Objects.requireNonNull(setPosition, "setPosition");
    }

    /**
     * {@return a list of values that implement {@link Positioned}}
     *
     * @param system the system that creates the positions
     * @param <I>    the type of the ids
     * @param <T>    the type of the values
     */
    public static <I, T extends Positioned<I>> LexicalList<I, T> of(Staquia system) {
        return new LexicalList<>(system, Positioned::getId, Positioned::getPosition, Positioned::setPosition);
    }

    /** {@return the system that creates the positions} */
    public Staquia system() {
        return system;
    }

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.isEmpty();
    }

    @Override
    public LexicalItem<I, T> get(int index) {
        Objects.checkIndex(index, size());
        var fromStart = index < size() / 2;
        var item = fromStart ? first : last;
        for (var steps = fromStart ? index : size() - 1 - index; steps > 0; steps--) {
            item = fromStart ? item.next() : item.previous();
        }
        return item;
    }

    @Override
    public Optional<LexicalItem<I, T>> first() {
        return Optional.ofNullable(first);
    }

    @Override
    public Optional<LexicalItem<I, T>> last() {
        return Optional.ofNullable(last);
    }

    @Override
    public Optional<LexicalItem<I, T>> selected() {
        return Optional.ofNullable(selected);
    }

    @Override
    public Optional<LexicalItem<I, T>> find(I id) {
        return Optional.ofNullable(item(id));
    }

    @Override
    public boolean contains(I id) {
        return item(id) != null;
    }

    @Override
    public boolean select(I id) {
        selected = item(id);
        return selected != null;
    }

    @Override
    public void deselect() {
        selected = null;
    }

    /** {@return the position before the first item}, the one {@link #addFirst} gives ({@code start} when empty). */
    @Override
    public Result<Position, PositionError> head() {
        return first != null ? system.previous(first.position()) : system.start();
    }

    /** {@return the position after the last item}, the one {@link #addLast} gives ({@code start} when empty). */
    @Override
    public Result<Position, PositionError> tail() {
        return last != null ? system.next(last.position()) : system.start();
    }

    /**
     * Adds a value at the end of the list, with the position after the last one (JavaScript {@code push}). Only the
     * new item gets a position: it is the row to insert.
     */
    @Override
    public Result<LexicalItem<I, T>, LexicalError> addLast(T value) {
        return ListLinks.add(this, value, true);
    }

    /** Adds a value at the start of the list, with the position before the first one (JavaScript {@code unshift}). */
    @Override
    public Result<LexicalItem<I, T>, LexicalError> addFirst(T value) {
        return ListLinks.add(this, value, false);
    }

    /** Removes an item and gives its value back. No other item changes: the row to delete is the only one. */
    @Override
    public Result<T, LexicalError> remove(I id) {
        return ListLinks.remove(this, id);
    }

    @Override
    public void clear() {
        items.clear();
        first = last = selected = null;
    }

    /**
     * Moves an item right after {@code after} and right before {@code before}: only its position changes, it is the
     * row to save. Both neighbors must be next to each other once the item leaves its place; an item that is already
     * there doesn't change. Either neighbor may be {@code null}, as they come from a request: only {@code after} moves
     * it to the end and only {@code before} to the start (like {@link #moveAfter} and {@link #moveBefore}).
     */
    @Override
    public Result<LexicalItem<I, T>, LexicalError> move(I id, I after, I before) {
        return ListMoves.move(this, id, after, before);
    }

    @Override
    public Result<LexicalItem<I, T>, LexicalError> moveAfter(I id, I after) {
        return ListMoves.move(this, id, Objects.requireNonNull(after, "after"), null);
    }

    @Override
    public Result<LexicalItem<I, T>, LexicalError> moveBefore(I id, I before) {
        return ListMoves.move(this, id, null, Objects.requireNonNull(before, "before"));
    }

    /**
     * {@return the affected items of replacing the content with these values}, the rows read
     * {@code ORDER BY position}: they must come sorted by valid positions, and it only checks them (none affected).
     *
     * @param values the rows
     */
    public Result<List<LexicalItem<I, T>>, LexicalError> load(Iterable<? extends T> values) {
        return load(values, false);
    }

    /**
     * {@return the affected items of replacing the content with these values}, repairing them: the same as
     * {@code load(values, true)}, named like the {@code set_untrusted} of the other languages.
     *
     * @param values the rows, in any order, with empty, invalid or repeated positions
     */
    public Result<List<LexicalItem<I, T>>, LexicalError> loadUntrusted(Iterable<? extends T> values) {
        return load(values, true);
    }

    /**
     * Replaces the content of the list with these values. Trusted, the values must come sorted by valid positions: it
     * only checks them, with one comparison per row. {@code untrusted} repairs them instead: sorts them by position
     * (the values without one go at the end), gives a new position to the empty, invalid and repeated ones, and spaces
     * every position again if they don't fit. On failure nothing changes.
     */
    @Override
    public Result<List<LexicalItem<I, T>>, LexicalError> load(Iterable<? extends T> values, boolean untrusted) {
        return ListLoads.load(this, Objects.requireNonNull(values, "values"), untrusted);
    }

    /**
     * Sorts the values (stable) and stacks new positions from {@code start}. Every position is spaced again, so the
     * affected items can be many: save them in one transaction. All or nothing: the room is checked first.
     */
    @Override
    public Result<List<LexicalItem<I, T>>, LexicalError> sort(Comparator<? super T> comparator) {
        return ListSpacing.sort(this, Objects.requireNonNull(comparator, "comparator"));
    }

    /** Spaces every position again keeping the order: the full repair when the list is crowded. All or nothing. */
    @Override
    public Result<List<LexicalItem<I, T>>, LexicalError> rebalance() {
        return ListSpacing.space(this, stream().toList());
    }

    /**
     * {@return the affected items of spacing again the positions around an item}, with {@link #DEFAULT_REACH}.
     *
     * @param id the id of the item
     */
    public Result<List<LexicalItem<I, T>>, LexicalError> repair(I id) {
        return repair(id, DEFAULT_REACH);
    }

    /**
     * Spaces again the positions around an item, keeping the order: the answer to a gap that is full (a
     * {@link LexicalError.Kind#POSITION} error from {@code move}). The item and {@code reach} items on each side get
     * positions spread evenly between the two items around them, at most two digits longer than {@code N}; when they
     * don't fit the reach is doubled. A window that reaches an end stacks its positions from the other side, one that
     * covers the whole list is a {@link #rebalance()}. Only the affected items are returned: the rows to save, in one
     * transaction. All or nothing.
     */
    @Override
    public Result<List<LexicalItem<I, T>>, LexicalError> repair(I id, int reach) {
        return ListSpacing.repair(this, id, reach);
    }

    @Override
    public Iterator<LexicalItem<I, T>> iterator() {
        return ListLinks.walk(first, true);
    }

    @Override
    public Iterable<LexicalItem<I, T>> reversed() {
        return () -> ListLinks.walk(last, false);
    }

    @Override
    public Stream<LexicalItem<I, T>> stream() {
        var flags = Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.SIZED;
        return StreamSupport.stream(Spliterators.spliterator(iterator(), size(), flags), false);
    }

    /** {@return the item with this id, or {@code null}} */
    LexicalItem<I, T> item(I id) {
        return id == null ? null : items.get(id);
    }

    /** Gives an item a new position, writing it into the value too. */
    void reposition(LexicalItem<I, T> item, Position position) {
        write.accept(item.value(), position.toString());
        item.position(position);
    }

    /** {@return a new item for a value}, writing its position into the value. */
    LexicalItem<I, T> wrap(I id, T value, Position position) {
        write.accept(value, position.toString());
        return new LexicalItem<>(id, value, position);
    }
}
