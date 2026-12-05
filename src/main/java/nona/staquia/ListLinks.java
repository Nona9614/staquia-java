package nona.staquia;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** Adding and removing items of a {@link LexicalList}: the links between the items and their ends. */
final class ListLinks {
    private ListLinks() {
    }

    /** Adds a value at the end ({@code last}) or at the start, with the position after or before the end item. */
    static <I, T> Result<LexicalItem<I, T>, LexicalError> add(LexicalList<I, T> list, T value, boolean last) {
        var id = list.id.apply(value);
        if (id == null) {
            return Result.err(LexicalError.invalidId());
        }
        if (list.items.containsKey(id)) {
            return Result.err(LexicalError.duplicateId(id));
        }
        var result = last ? list.tail() : list.head();
        if (!(result instanceof Result.Ok<Position, PositionError> ok)) {
            return Result.err(LexicalError.fromPosition(result.error(), id));
        }
        I key = id;
        var item = list.wrap(key, value, ok.value());
        if (last) {
            item.previous(list.last);
            if (list.last != null) {
                list.last.next(item);
            } else {
                list.first = item;
            }
            list.last = item;
        } else {
            item.next(list.first);
            if (list.first != null) {
                list.first.previous(item);
            } else {
                list.last = item;
            }
            list.first = item;
        }
        list.items.put(key, item);
        return Result.ok(item);
    }

    /** Removes an item and gives its value back. */
    static <I, T> Result<T, LexicalError> remove(LexicalList<I, T> list, I id) {
        var item = list.item(id);
        if (item == null) {
            return Result.err(LexicalError.notFound(id));
        }
        list.items.remove(id);
        unlink(list, item);
        if (list.selected == item) {
            list.selected = null;
        }
        return Result.ok(item.value());
    }

    /** Joins the neighbors of an item that leaves its place. */
    static <I, T> void unlink(LexicalList<I, T> list, LexicalItem<I, T> item) {
        if (item.previous() != null) {
            item.previous().next(item.next());
        } else {
            list.first = item.next();
        }
        if (item.next() != null) {
            item.next().previous(item.previous());
        } else {
            list.last = item.previous();
        }
        item.previous(null);
        item.next(null);
    }

    /** {@return the items from {@code start}, following their next ({@code forward}) or previous links} */
    static <I, T> Iterator<LexicalItem<I, T>> walk(LexicalItem<I, T> start, boolean forward) {
        return new Iterator<>() {
            private LexicalItem<I, T> current = start;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public LexicalItem<I, T> next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                var item = current;
                current = forward ? item.next() : item.previous();
                return item;
            }
        };
    }

    /** Appends an item at the end, for the lists that are built in order. */
    static <I, T> void append(LexicalList<I, T> list, LexicalItem<I, T> item) {
        item.previous(list.last);
        if (list.last != null) {
            list.last.next(item);
        } else {
            list.first = item;
        }
        list.last = item;
        list.items.put(item.id(), item);
    }
}
