package nona.staquia;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

/** Loading the rows of a {@link LexicalList}: checking them, or repairing them when they are untrusted. */
final class ListLoads {
    private ListLoads() {
    }

    /** Replaces the content of the list with these values; nothing changes on failure. */
    static <I, T> Result<List<LexicalItem<I, T>>, LexicalError> load(LexicalList<I, T> list,
            Iterable<? extends T> values, boolean untrusted) {
        var rows = new ArrayList<T>();
        values.forEach(rows::add);
        var idError = checkIds(list, rows);
        if (idError != null) {
            return Result.err(idError);
        }
        // Forges the positions without writing them into the values: nothing must change on failure
        var forger = list.system.deterministic();
        var originals = new Position[rows.size()];
        for (var i = 0; i < rows.size(); i++) {
            var stored = list.position.apply(rows.get(i));
            stored = stored == null ? "" : stored;
            PositionError reason = null;
            if (!stored.isEmpty()) {
                var forged = forger.forge(stored);
                if (forged instanceof Result.Ok<Position, PositionError> ok) {
                    originals[i] = ok.value();
                    continue;
                }
                reason = forged.error();
            }
            if (!untrusted) {
                return Result.err(LexicalError.invalidPosition(list.id.apply(rows.get(i)), stored, reason));
            }
        }
        int[] order;
        Position[] positions;
        if (untrusted) {
            var repaired = Spacing.repaired(originals);
            order = repaired.order();
            positions = repaired.positions();
            if (!Spacing.fill(forger, positions)) {
                var spaceError = Spacing.respace(forger, positions);
                if (spaceError != null) {
                    return Result.err(LexicalError.fromPosition(spaceError, null));
                }
            }
        } else {
            order = IntStream.range(0, rows.size()).toArray();
            positions = originals;
            for (var i = 1; i < rows.size(); i++) {
                if (positions[i - 1].compareTo(positions[i]) >= 0) {
                    return Result.err(LexicalError.notOrdered(i, list.id.apply(rows.get(i - 1)),
                            list.position.apply(rows.get(i - 1)), list.id.apply(rows.get(i)),
                            list.position.apply(rows.get(i))));
                }
            }
        }
        // Everything is valid: replaces the content
        list.clear();
        var affected = new ArrayList<LexicalItem<I, T>>();
        for (var k = 0; k < order.length; k++) {
            var index = order[k];
            var position = positions[k];
            var row = rows.get(index);
            I id = list.id.apply(row);
            var item = list.wrap(id, row, position);
            if (!position.equals(originals[index])) {
                affected.add(item);
            }
            ListLinks.append(list, item);
        }
        return Result.ok(List.copyOf(affected));
    }

    /** {@return the error of a row without an id or with a repeated one, else {@code null}} */
    private static <I, T> LexicalError checkIds(LexicalList<I, T> list, List<T> rows) {
        var ids = new HashSet<I>();
        for (var row : rows) {
            I id = list.id.apply(row);
            if (id == null) {
                return LexicalError.invalidId();
            }
            if (!ids.add(id)) {
                return LexicalError.duplicateId(id);
            }
        }
        return null;
    }
}
