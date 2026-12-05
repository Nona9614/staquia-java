package nona.staquia;

/**
 * A {@link LexicalList} operation failed: {@code kind} tells why and {@code id} is the item that caused it, if any.
 * When an operation returns an error, neither the list nor your objects were changed, so it is safe to fix the cause
 * and try again. When a position caused it, {@code cause} is that {@link PositionError}.
 *
 * @param kind    why the operation failed
 * @param message what failed and how to fix it
 * @param id      the id of the item that caused it, or {@code null}
 * @param cause   the position error behind a {@link Kind#POSITION} error, or {@code null}
 */
public record LexicalError(Kind kind, String message, Object id, PositionError cause) implements StaquiaError {

    /** Why a {@link LexicalList} operation failed. */
    public enum Kind {
        /** The item, or a neighbor passed to {@code move}, is not in the list. */
        NOT_FOUND,

        /** The neighbors passed to {@code move} are not next to each other, or one is the item itself. */
        NOT_ADJACENT,

        /**
         * A position could not be created (threshold or overflow), is empty or invalid, or {@code move} got no neighbor
         * to create it from.
         */
        POSITION,

        /** An item whose id is {@code null}. */
        INVALID_ID,

        /** An item with an id that is already in the list. */
        DUPLICATE_ID,

        /** {@code load} received items that are not sorted by position. */
        NOT_ORDERED,
    }

    static LexicalError fromPosition(PositionError error, Object id) {
        return new LexicalError(Kind.POSITION, error.message(), id, error);
    }

    static LexicalError notFound(Object id) {
        return new LexicalError(Kind.NOT_FOUND, "The item was not found using the id " + Texts.show(id) + ".", id, null);
    }

    static LexicalError duplicateId(Object id) {
        return new LexicalError(Kind.DUPLICATE_ID, "The item id " + Texts.show(id) + " already exists in the list.", id,
                null);
    }

    static LexicalError invalidId() {
        return new LexicalError(Kind.INVALID_ID, "The item id can't be null.", null, null);
    }

    /** {@code move} received no neighbor, so there is no position to create ({@code POSITION}, like JavaScript). */
    static LexicalError missingNeighbors(Object id) {
        return new LexicalError(Kind.POSITION, "At least the item before or after must be provided to move the item (id: "
                + Texts.show(id) + ").", id, null);
    }

    static LexicalError selfNeighbor(Object id) {
        return new LexicalError(Kind.NOT_ADJACENT, "The item (id: " + Texts.show(id) + ") can't be moved next to itself.",
                id, null);
    }

    /** The neighbors given to {@code move} are not next to each other (with one neighbor: it is not an end). */
    static LexicalError notAdjacent(Object id, Object after, Object before) {
        String message;
        if (after != null && before != null) {
            message = "The item before (id: " + Texts.show(after) + ") and the item after (id: " + Texts.show(before)
                    + ") are not adjacent.";
        } else if (after != null) {
            message = "The item before (id: " + Texts.show(after)
                    + ") is not the last item, an item after must be provided.";
        } else {
            message = "The item after (id: " + Texts.show(before)
                    + ") is not the first item, an item before must be provided.";
        }
        return new LexicalError(Kind.NOT_ADJACENT, message, id, null);
    }

    /** {@code load} received an item without a valid position. */
    static LexicalError invalidPosition(Object id, String position, PositionError reason) {
        var why = reason == null ? "The position is empty." : reason.message();
        return new LexicalError(Kind.POSITION, "The item (id: " + Texts.show(id) + ") has the invalid position "
                + Texts.show(position) + ". " + why + " Load it untrusted, load(values, true), to repair it.", id, reason);
    }

    /** {@code load} received positions that are not in ascending order. */
    static LexicalError notOrdered(int index, Object previousId, String previous, Object id, String position) {
        return new LexicalError(Kind.NOT_ORDERED, "The positions are not in ascending order (index " + index + ": id "
                + Texts.show(id) + " " + Texts.show(position) + " is not after id " + Texts.show(previousId) + " "
                + Texts.show(previous) + "). Check that the database compares positions byte by byte (Postgres: COLLATE"
                + " \"C\"); if the rows really are unsorted, load them untrusted, load(values, true), to sort and repair"
                + " them.", id, null);
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message;
    }
}
