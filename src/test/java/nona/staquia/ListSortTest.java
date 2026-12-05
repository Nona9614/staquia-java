package nona.staquia;

import static nona.staquia.ListSupport.assertLexicalError;
import static nona.staquia.ListSupport.assertLinks;
import static nona.staquia.ListSupport.create;
import static nona.staquia.ListSupport.exhaust;
import static nona.staquia.ListSupport.newList;
import static nona.staquia.ListSupport.order;
import static nona.staquia.ListSupport.positionAt;
import static nona.staquia.ListSupport.positions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import nona.staquia.ListSupport.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Sorting, rebalancing and repairing: the port of the JavaScript list specs. */
class ListSortTest {
    private static final Comparator<Value> BY_ID = Comparator.comparing(Value::getId);

    /** {@code N} has one digit from "a" to "c": sorting has room for "b!" and "c!" only. */
    private static LexicalList<Integer, Value> noRoom() {
        LexicalList<Integer, Value> items = LexicalList.of(Staquia.create('!', 'a', 'c', 1, 3, 0.0));
        items.load(List.of(new Value(1, "a!"), new Value(2, "b!"), new Value(3, "c!"))).unwrap();
        return items;
    }

    private static List<Integer> ids(Result<List<LexicalItem<Integer, Value>>, LexicalError> result) {
        return result.unwrap().stream().map(LexicalItem::id).toList();
    }

    private static int[] range(int from, int to) {
        return IntStream.rangeClosed(from, to).toArray();
    }

    @Test
    @DisplayName("lexical_list_sort_empty: Should sort an empty list without errors")
    void sortEmpty() {
        var items = newList();
        assertEquals(List.of(), ids(items.sort(BY_ID)));
        assertLinks(items);
    }

    @Test
    @DisplayName("lexical_list_sort_already_sorted: Should not affect any item when the list is already sorted")
    void sortAlreadySorted() {
        var items = create(1, 2, 3);
        assertEquals(List.of(), ids(items.sort(BY_ID)));
        assertLinks(items, 1, 2, 3);
    }

    @Test
    @DisplayName("lexical_list_sort_reverse: Should reverse the list, relinking items and reporting changed positions")
    void sortReverse() {
        var items = create(1, 2, 3);
        assertEquals(List.of(3, 1), ids(items.sort(BY_ID.reversed())));
        assertLinks(items, 3, 2, 1);
        assertEquals(List.of(positionAt(0), positionAt(1), positionAt(2)), positions(items));
    }

    @Test
    @DisplayName("lexical_list_sort_is_stable: Should keep the order of equal values")
    void sortIsStable() {
        var items = create(1, 2, 3, 4);
        items.sort(Comparator.comparing(value -> value.getId() % 2)).unwrap();
        assertLinks(items, 2, 4, 1, 3);
    }

    @Test
    @DisplayName("lexical_list_sort_after_moves: Should normalize positions after moves when rebalancing")
    void sortAfterMoves() {
        var items = create(1, 2, 3, 4);
        items.move(4, 1, 2).unwrap();
        items.moveAfter(1, 3).unwrap();
        assertLinks(items, 4, 2, 3, 1);
        items.rebalance().unwrap();
        assertLinks(items, 4, 2, 3, 1);
        assertEquals(IntStream.range(0, 4).mapToObj(ListSupport::positionAt).toList(), positions(items));
    }

    @Test
    @DisplayName("lexical_list_sort_without_room: Should not change the list nor the objects when the system has no room")
    void sortWithoutRoom() {
        List<Function<LexicalList<Integer, Value>, Result<List<LexicalItem<Integer, Value>>, LexicalError>>> operations =
                List.of(items -> items.sort(BY_ID.reversed()), LexicalList::rebalance, items -> items.repair(2));
        for (var operation : operations) {
            var items = noRoom();
            assertLexicalError(operation.apply(items), LexicalError.Kind.POSITION);
            assertLinks(items, 1, 2, 3);
            assertEquals(List.of("a!", "b!", "c!"), positions(items));
            assertEquals(List.of("a!", "b!", "c!"), items.stream().map(item -> item.value().getPosition()).toList());
        }
    }

    @Test
    @DisplayName("lexical_list_rebalance: Should rebalance keeping the order and report only the changed positions")
    void rebalance() {
        var items = create(1, 2, 3);
        items.move(3, 1, 2).unwrap();
        // The first item keeps the start position so it must not be reported
        assertEquals(List.of(3, 2), ids(items.rebalance()));
        assertLinks(items, 1, 3, 2);
        assertEquals(List.of(positionAt(0), positionAt(1), positionAt(2)), positions(items));
    }

    @Test
    @DisplayName("lexical_list_repair: Should repair an exhausted gap changing only the items near it")
    void repair() {
        var items = create(range(1, 40));
        var exhausted = exhaust(items, 10, 11);
        var before = order(items);
        var affected = items.repair(exhausted[0]).unwrap();
        assertTrue(affected.size() >= 1 && affected.size() <= 17);
        affected.forEach(item -> assertTrue(item.position().length() <= 6));
        assertLinks(items, before.stream().mapToInt(Integer::intValue).toArray());
        items.move(exhausted[1], exhausted[0], 11).unwrap();
    }

    @Test
    @DisplayName("lexical_list_repair_spaced: Should not change the positions that are already spaced")
    void repairSpaced() {
        var expected = range(1, 40);
        var items = create(expected);
        assertEquals(List.of(), ids(items.repair(20)));
        assertLinks(items, expected);
    }

    @Test
    @DisplayName("lexical_list_repair_at_an_end: Should stack the positions from the other side when the window reaches an end")
    void repairAtAnEnd() {
        var items = create(range(1, 20));
        var exhausted = exhaust(items, 1, 2);
        var before = order(items);
        var affected = items.repair(exhausted[0]).unwrap();
        assertFalse(affected.isEmpty());
        affected.forEach(item -> assertEquals(5, item.position().length()));
        assertLinks(items, before.stream().mapToInt(Integer::intValue).toArray());
        items.move(exhausted[1], exhausted[0], 2).unwrap();
    }

    @Test
    @DisplayName("lexical_list_repair_whole_list: Should rebalance when the window covers the whole list")
    void repairWholeList() {
        var items = create(1, 2, 3);
        items.move(3, 1, 2).unwrap();
        assertEquals(List.of(3, 2), ids(items.repair(3)));
        assertLinks(items, 1, 3, 2);
        assertEquals(List.of(positionAt(0), positionAt(1), positionAt(2)), positions(items));
    }

    @Test
    @DisplayName("lexical_list_repair_reach: Should grow the window until the items fit")
    void repairReach() {
        var items = create(range(1, 40));
        var exhausted = exhaust(items, 10, 11);
        var before = order(items);
        items.repair(exhausted[0], 0).unwrap();
        assertLinks(items, before.stream().mapToInt(Integer::intValue).toArray());
        items.move(exhausted[1], exhausted[0], 11).unwrap();
    }

    @Test
    @DisplayName("lexical_list_repair_not_found: Should fail with NotFound when there is no item with the id")
    void repairNotFound() {
        var items = create(1, 2);
        assertLexicalError(items.repair(3), LexicalError.Kind.NOT_FOUND);
        assertLinks(items, 1, 2);
    }
}
