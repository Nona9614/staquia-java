package nona.staquia;

import static nona.staquia.ListSupport.assertLexicalError;
import static nona.staquia.ListSupport.assertLinks;
import static nona.staquia.ListSupport.create;
import static nona.staquia.ListSupport.newList;
import static nona.staquia.ListSupport.positionAt;
import static nona.staquia.ListSupport.positions;
import static nona.staquia.ListSupport.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import nona.staquia.ListSupport.Mulberry32;
import nona.staquia.ListSupport.Named;
import nona.staquia.ListSupport.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The ends, the ids, random operations and edge cases: the port of the JavaScript list specs. */
class ListIntegrityTest {

    private static int[] array(List<Integer> ids) {
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    private static void assertHead(LexicalList<Integer, Value> items) {
        var head = items.head().unwrap();
        var first = items.first().orElseThrow().position();
        assertEquals(specSystem().previous(first).unwrap(), head);
        assertTrue(head.isBefore(first));
    }

    private static void assertTail(LexicalList<Integer, Value> items) {
        var tail = items.tail().unwrap();
        var last = items.last().orElseThrow().position();
        assertEquals(specSystem().next(last).unwrap(), tail);
        assertTrue(last.isBefore(tail));
    }

    @Test
    @DisplayName("lexical_list_ends: The head and the tail follow the first and the last item and change nothing")
    void ends() {
        assertEquals(positionAt(0), newList().head().unwrap().toString());
        assertEquals(positionAt(0), newList().tail().unwrap().toString());
        var items = create(1, 2, 3);
        var before = positions(items);
        assertHead(items);
        assertTail(items);
        assertEquals(positionAt(3), items.tail().unwrap().toString());
        assertEquals(before, positions(items));
        items.remove(1).unwrap();
        items.moveAfter(2, 3).unwrap();
        assertHead(items);
        assertTail(items);
        var loaded = newList();
        loaded.load(List.of(new Value(1, "bbbb"), new Value(2, "cccc"))).unwrap();
        assertHead(loaded);
        assertTail(loaded);
    }

    @Test
    @DisplayName("lexical_list_randomized: Should keep the list consistent against a reference array on random operations")
    void randomized() {
        var random = new Mulberry32(0x5EED);
        var items = newList();
        var reference = new ArrayList<Integer>();
        var nextId = 0;
        for (var step = 0; step < 400; step++) {
            var roll = random.next();
            if (reference.size() < 2 || roll < 0.25) {
                items.addLast(new Value(nextId)).unwrap();
                reference.add(nextId++);
            } else if (roll < 0.45) {
                items.addFirst(new Value(nextId)).unwrap();
                reference.add(0, nextId++);
            } else if (roll < 0.6) {
                var id = random.pick(reference);
                items.remove(id).unwrap();
                reference.remove(Integer.valueOf(id));
            } else {
                var id = random.pick(reference);
                var others = new ArrayList<>(reference.stream().filter(other -> other != id).toList());
                var gap = (int) (random.next() * (others.size() + 1));
                var after = gap > 0 ? others.get(gap - 1) : null;
                var before = gap < others.size() ? others.get(gap) : null;
                var moved = items.move(id, after, before);
                if (moved.isOk()) {
                    others.add(gap, id);
                    reference = others;
                } else {
                    assertEquals(LexicalError.Kind.POSITION, moved.error().kind());
                    assertLinks(items, array(reference));
                    items.rebalance().unwrap();
                }
            }
            assertLinks(items, array(reference));
        }
    }

    @Test
    @DisplayName("lexical_list_zero_and_string_ids: Should work with id 0 and with string ids, the empty one included")
    void zeroAndStringIds() {
        var items = create(0, 1, 2);
        items.move(2, 0, 1).unwrap();
        items.repair(2).unwrap();
        assertLinks(items, 0, 2, 1);
        items.moveAfter(0, 1).unwrap();
        assertLinks(items, 2, 1, 0);
        LexicalList<String, Named> named = LexicalList.of(specSystem());
        for (var name : new String[] {"", "a", "b", "c"}) {
            named.addLast(new Named(name)).unwrap();
        }
        named.remove("a").unwrap();
        named.move("", "b", "c").unwrap();
        named.addFirst(new Named("d")).unwrap();
        assertEquals(List.of("d", "b", "", "c"), named.stream().map(LexicalItem::id).toList());
        var empty = named.find("").orElseThrow();
        assertEquals("b", empty.previous().id());
        assertEquals("c", empty.next().id());
    }

    @Test
    @DisplayName("lexical_list_move_changes_single_position: Should only change the position of the moved item")
    void moveChangesSinglePosition() {
        var items = create(1, 2, 3, 4, 5);
        Integer[][] moves = {{5, 1, 2}, {1, 4, null}, {3, 4, 1}, {2, null, 5}};
        for (var move : moves) {
            var old = IntStream.rangeClosed(1, 5).mapToObj(id -> items.find(id).orElseThrow().value().getPosition()).toList();
            items.move(move[0], move[1], move[2]).unwrap();
            var now = IntStream.rangeClosed(1, 5).mapToObj(id -> items.find(id).orElseThrow().value().getPosition()).toList();
            for (var other = 1; other <= 5; other++) {
                assertEquals(other == move[0], !now.get(other - 1).equals(old.get(other - 1)));
            }
        }
    }

    @Test
    @DisplayName("lexical_list_rebuild_from_stored_positions: Should rebuild the same list from the stored positions sorted as strings")
    void rebuildFromStoredPositions() {
        var items = create(1, 2, 3, 4, 5, 6);
        items.move(6, 1, 2).unwrap();
        items.moveBefore(2, 1).unwrap();
        items.addFirst(new Value(7)).unwrap();
        items.remove(4).unwrap();
        items.move(7, 3, 5).unwrap();
        items.move(1, 6, 3).unwrap();
        int[] expected = {2, 6, 1, 3, 7, 5};
        assertLinks(items, expected);
        // The rows of a database, ORDER BY position
        var records = items.stream().map(item -> new Value(item.id(), item.value().getPosition()))
                .sorted(Comparator.comparing(Value::getPosition)).toList();
        var reloaded = newList();
        reloaded.load(records).unwrap();
        assertLinks(reloaded, expected);
    }

    @Test
    @DisplayName("lexical_list_threshold_and_rebalance: Should fail without changes when a gap is exhausted and recover after rebalancing")
    void thresholdAndRebalance() {
        var items = create(1, 2, 3);
        var order = new ArrayList<>(List.of(1, 2, 3));
        var exhausted = false;
        for (var i = 0; i < 500 && !exhausted; i++) {
            var first = items.first().orElseThrow();
            var last = items.last().orElseThrow();
            var before = positions(items);
            var moved = items.move(last.id(), first.id(), first.next().id());
            if (moved.isErr()) {
                assertLinks(items, array(order));
                assertEquals(before, positions(items));
                assertEquals(LexicalError.Kind.POSITION, moved.error().kind());
                assertInstanceOf(ThresholdReachedError.class, moved.error().cause());
                exhausted = true;
                break;
            }
            order.remove(last.id());
            order.add(1, last.id());
            assertLinks(items, array(order));
        }
        assertTrue(exhausted, "The gap was never exhausted.");
        items.rebalance().unwrap();
        assertLinks(items, array(order));
        var first = items.first().orElseThrow();
        items.move(items.last().orElseThrow().id(), first.id(), first.next().id()).unwrap();
    }

    @Test
    @DisplayName("lexical_list_push_past_n_end: Should fail without changes at the ends of N and recover after rebalancing")
    void pushPastNEnd() {
        var items = newList();
        items.load(List.of(new Value(1, "zzzy"))).unwrap();
        items.addLast(new Value(2)).unwrap();
        assertEquals("zzzz!", items.last().orElseThrow().position().toString());
        assertLexicalError(items.addLast(new Value(3)), LexicalError.Kind.POSITION);
        assertLinks(items, 1, 2);
        items.rebalance().unwrap();
        items.addLast(new Value(3)).unwrap();
        assertLinks(items, 1, 2, 3);
        var start = newList();
        start.load(List.of(new Value(1, "!!!a"))).unwrap();
        start.addFirst(new Value(2)).unwrap();
        assertEquals("!!!!!", start.first().orElseThrow().position().toString());
        assertLexicalError(start.addFirst(new Value(3)), LexicalError.Kind.POSITION);
        start.rebalance().unwrap();
        start.addFirst(new Value(3)).unwrap();
        assertLinks(start, 3, 2, 1);
    }
}
