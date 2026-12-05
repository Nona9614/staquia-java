package nona.staquia;

/** Moving an item of a {@link LexicalList} between two neighbors, or to an end. */
final class ListMoves {
    private ListMoves() {
    }

    /** Moves an item between {@code after} and {@code before}; {@code null} for a neighbor means an end. */
    static <I, T> Result<LexicalItem<I, T>, LexicalError> move(LexicalList<I, T> list, I id, I after, I before) {
        var item = list.item(id);
        if (item == null) {
            return Result.err(LexicalError.notFound(id));
        }
        var left = after != null ? list.item(after) : null;
        if (after != null && left == null) {
            return Result.err(LexicalError.notFound(after));
        }
        var right = before != null ? list.item(before) : null;
        if (before != null && right == null) {
            return Result.err(LexicalError.notFound(before));
        }
        var error = checkPlace(item, left, right);
        if (error != null) {
            return Result.err(error);
        }
        // Already in the requested place, nothing to do
        if (item.previous() == left && item.next() == right) {
            return Result.ok(item);
        }
        var system = list.system;
        Result<Position, PositionError> result;
        if (left != null && right != null) {
            result = system.core(left.position(), right.position());
        } else {
            result = left != null ? system.next(left.position()) : system.previous(right.position());
        }
        if (!(result instanceof Result.Ok<Position, PositionError> ok)) {
            return Result.err(LexicalError.fromPosition(result.error(), id));
        }
        // Unlinks the item from its place and wires it into the new one
        ListLinks.unlink(list, item);
        item.previous(left);
        item.next(right);
        if (left != null) {
            left.next(item);
        } else {
            list.first = item;
        }
        if (right != null) {
            right.previous(item);
        } else {
            list.last = item;
        }
        list.reposition(item, ok.value());
        return Result.ok(item);
    }

    /**
     * {@return why the item can't go between these neighbors, {@code null} if it can}. The adjacency is checked as if
     * the item was already unlinked from its place.
     */
    private static <I, T> LexicalError checkPlace(LexicalItem<I, T> item, LexicalItem<I, T> left,
            LexicalItem<I, T> right) {
        if (left == null && right == null) {
            return LexicalError.missingNeighbors(item.id());
        }
        if (left == item || right == item) {
            return LexicalError.selfNeighbor(item.id());
        }
        boolean adjacent;
        if (left != null) {
            adjacent = (left.next() == item ? item.next() : left.next()) == right;
        } else {
            adjacent = (right.previous() == item ? item.previous() : right.previous()) == null;
        }
        return adjacent
                ? null
                : LexicalError.notAdjacent(item.id(), left == null ? null : left.id(), right == null ? null : right.id());
    }
}
