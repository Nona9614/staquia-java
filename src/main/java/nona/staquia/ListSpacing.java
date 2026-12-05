package nona.staquia;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Spacing many items of a {@link LexicalList} at once: sorting, rebalancing and repairing. */
final class ListSpacing {
    private ListSpacing() {
    }

    /** Sorts the values (stable: {@link List#sort} keeps the order of equal values) and spaces them. */
    static <I, T> Result<List<LexicalItem<I, T>>, LexicalError> sort(LexicalList<I, T> list,
            Comparator<? super T> comparator) {
        var items = new ArrayList<>(list.stream().toList());
        items.sort((left, right) -> comparator.compare(left.value(), right.value()));
        return space(list, items);
    }

    /** Gives these items, in this order, positions stacked from {@code start}. All or nothing. */
    static <I, T> Result<List<LexicalItem<I, T>>, LexicalError> space(LexicalList<I, T> list,
            List<LexicalItem<I, T>> items) {
        var affected = new ArrayList<LexicalItem<I, T>>();
        if (items.isEmpty()) {
            return Result.ok(List.of());
        }
        var forger = list.system.deterministic();
        var start = forger.start();
        if (!(start instanceof Result.Ok<Position, PositionError> ok)) {
            return Result.err(LexicalError.fromPosition(start.error(), null));
        }
        // Checked without creating every position at once: a list of millions of items would hold them twice
        var room = list.system.stackRoom(items.size());
        if (room.isPresent()) {
            return Result.err(LexicalError.fromPosition(room.get(), null));
        }
        var position = ok.value();
        for (var k = 0; k < items.size(); k++) {
            if (k > 0) {
                // Can't fail: stackRoom verified that every next fits
                position = forger.next(position).unwrap();
            }
            var item = items.get(k);
            if (!item.position().equals(position)) {
                list.reposition(item, position);
                affected.add(item);
            }
            item.previous(k > 0 ? items.get(k - 1) : null);
            item.next(k + 1 < items.size() ? items.get(k + 1) : null);
        }
        list.first = items.get(0);
        list.last = items.get(items.size() - 1);
        return Result.ok(List.copyOf(affected));
    }

    /** Spaces again the item and {@code reach} items on each side, doubling the reach until they fit. */
    static <I, T> Result<List<LexicalItem<I, T>>, LexicalError> repair(LexicalList<I, T> list, I id, int reach) {
        var item = list.item(id);
        if (item == null) {
            return Result.err(LexicalError.notFound(id));
        }
        reach = Math.max(reach, 0);
        List<LexicalItem<I, T>> window;
        List<Position> positions;
        while (true) {
            window = window(item, reach);
            var before = window.get(0).previous();
            var after = window.get(window.size() - 1).next();
            if (before == null && after == null) {
                return space(list, list.stream().toList());
            }
            positions = positionsBetween(list.system, before == null ? null : before.position(),
                    after == null ? null : after.position(), window.size());
            if (positions != null) {
                break;
            }
            reach = Math.max(reach * 2, 1);
        }
        var affected = new ArrayList<LexicalItem<I, T>>();
        for (var k = 0; k < window.size(); k++) {
            if (!window.get(k).position().equals(positions.get(k))) {
                list.reposition(window.get(k), positions.get(k));
                affected.add(window.get(k));
            }
        }
        return Result.ok(List.copyOf(affected));
    }

    /** {@return the item and {@code reach} items on each side of it, in order} */
    private static <I, T> List<LexicalItem<I, T>> window(LexicalItem<I, T> item, int reach) {
        var window = new ArrayList<LexicalItem<I, T>>();
        for (var current = item.previous(); current != null && window.size() < reach; current = current.previous()) {
            window.add(current);
        }
        Collections.reverse(window);
        window.add(item);
        var after = 0;
        for (var current = item.next(); current != null && after < reach; current = current.next(), after++) {
            window.add(current);
        }
        return window;
    }

    /**
     * {@return {@code count} positions between two others, or stacked from the one there is}; {@code null} if they
     * don't fit.
     */
    private static List<Position> positionsBetween(Staquia system, Position left, Position right, int count) {
        if (left != null && right != null) {
            return system.spread(left, right, count).orElse(null);
        }
        var forger = system.deterministic();
        var positions = new ArrayList<Position>(count);
        var reference = left != null ? left : right;
        for (var i = 0; i < count; i++) {
            var result = left != null ? forger.next(reference) : forger.previous(reference);
            if (!(result instanceof Result.Ok<Position, PositionError> ok)) {
                return null;
            }
            positions.add(reference = ok.value());
        }
        if (left == null) {
            Collections.reverse(positions);
        }
        return positions;
    }
}
