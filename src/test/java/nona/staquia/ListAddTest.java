package nona.staquia;

import static nona.staquia.ListSupport.assertLexicalError;
import static nona.staquia.ListSupport.assertLinks;
import static nona.staquia.ListSupport.create;
import static nona.staquia.ListSupport.newList;
import static nona.staquia.ListSupport.positionAt;
import static nona.staquia.ListSupport.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import nona.staquia.ListSupport.Named;
import nona.staquia.ListSupport.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Adding items: the port of the JavaScript list specs, with {@code push} and {@code unshift} named {@code addLast} and {@code addFirst}. */
class ListAddTest {

    @Test
    @DisplayName("lexical_list_new_is_empty: A new list should be empty")
    void newIsEmpty() {
        var items = newList();
        assertLinks(items);
        assertTrue(items.selected().isEmpty());
        assertThrows(IndexOutOfBoundsException.class, () -> items.get(0));
    }

    @Test
    @DisplayName("lexical_list_push_item_to_empty_list: Should push a single item to an empty list")
    void pushItemToEmptyList() {
        var items = newList();
        var value = new Value(1);
        var item = items.addLast(value).unwrap();
        assertEquals(1, item.id());
        assertEquals(positionAt(0), item.position().toString());
        assertEquals(positionAt(0), value.getPosition());
        assertNull(item.previous());
        assertNull(item.next());
        assertLinks(items, 1);
    }

    @Test
    @DisplayName("lexical_list_push_multiple_items: Should push multiple items, linking them in both directions")
    void pushMultipleItems() {
        var items = create(1, 2, 3);
        var first = items.find(1).orElseThrow();
        var second = items.find(2).orElseThrow();
        var third = items.find(3).orElseThrow();
        assertNull(first.previous());
        assertSame(second, first.next());
        assertSame(first, second.previous());
        assertSame(third, second.next());
        assertSame(second, third.previous());
        assertNull(third.next());
        assertEquals(List.of(positionAt(0), positionAt(1), positionAt(2)),
                List.of(first.position().toString(), second.position().toString(), third.position().toString()));
        assertLinks(items, 1, 2, 3);
    }

    @Test
    @DisplayName("lexical_list_push_ignores_incoming_position: Should ignore the incoming position and always append at the tail")
    void pushIgnoresIncomingPosition() {
        var items = create(1);
        assertEquals(positionAt(1), items.addLast(new Value(2, "aaaa")).unwrap().position().toString());
        assertLinks(items, 1, 2);
    }

    @Test
    @DisplayName("lexical_list_push_many_items: Should push many items keeping the list consistent")
    void pushManyItems() {
        var ids = IntStream.rangeClosed(1, 50).toArray();
        assertLinks(create(ids), ids);
    }

    @Test
    @DisplayName("lexical_list_push_invalid_id: Should reject items with a null or repeated id, leaving the list unchanged")
    void pushInvalidId() {
        var items = create(1);
        assertLexicalError(items.addLast(new Value(1)), LexicalError.Kind.DUPLICATE_ID);
        assertLinks(items, 1);
        LexicalList<String, Named> named = LexicalList.of(specSystem());
        assertLexicalError(named.addLast(new Named(null)), LexicalError.Kind.INVALID_ID);
        assertLexicalError(named.addFirst(new Named(null)), LexicalError.Kind.INVALID_ID);
        assertTrue(named.isEmpty());
    }

    @Test
    @DisplayName("lexical_list_unshift_multiple_items: Should unshift multiple items, linking them in both directions")
    void unshiftMultipleItems() {
        var items = newList();
        for (var id : new int[] {1, 2, 3}) {
            items.addFirst(new Value(id)).unwrap();
        }
        assertEquals(positionAt(0), items.find(1).orElseThrow().position().toString());
        assertLinks(items, 3, 2, 1);
    }

    @Test
    @DisplayName("lexical_list_unshift_ignores_incoming_position: Should ignore the incoming position and always insert at the head")
    void unshiftIgnoresIncomingPosition() {
        var items = create(1);
        var expected = specSystem().previous(items.find(1).orElseThrow().position()).unwrap().toString();
        assertEquals(expected, items.addFirst(new Value(2, "zzzz")).unwrap().position().toString());
        assertLinks(items, 2, 1);
    }

    @Test
    @DisplayName("lexical_list_unshift_many_items: Should unshift many items keeping the list consistent")
    void unshiftManyItems() {
        var items = newList();
        for (var id = 1; id <= 50; id++) {
            items.addFirst(new Value(id)).unwrap();
        }
        assertLinks(items, IntStream.rangeClosed(1, 50).map(i -> 51 - i).toArray());
    }

    @Test
    @DisplayName("lexical_list_unshift_and_push: Should mix push and unshift keeping the list consistent")
    void unshiftAndPush() {
        var items = newList();
        items.addLast(new Value(1)).unwrap();
        items.addFirst(new Value(2)).unwrap();
        items.addLast(new Value(3)).unwrap();
        items.addFirst(new Value(4)).unwrap();
        assertLinks(items, 4, 2, 1, 3);
    }

    @Test
    @DisplayName("lexical_list_unshift_after_mutations: Should keep unshifting after the first item is deleted or moved")
    void unshiftAfterMutations() {
        var items = create(1, 2, 3);
        items.remove(1).unwrap();
        items.addFirst(new Value(4)).unwrap();
        assertLinks(items, 4, 2, 3);
        items.moveBefore(3, 4).unwrap();
        items.addFirst(new Value(5)).unwrap();
        assertLinks(items, 5, 3, 4, 2);
    }

    @Test
    @DisplayName("lexical_list_unshift_after_emptied: Should accept unshifted items after the list was emptied")
    void unshiftAfterEmptied() {
        var items = create(1);
        items.remove(1).unwrap();
        items.addFirst(new Value(2)).unwrap();
        items.addFirst(new Value(3)).unwrap();
        assertLinks(items, 3, 2);
    }

    /** A record can't implement {@link Positioned} (it has no setter): the list takes functions for it. */
    record Row(int id, String position) {
    }

    @Test
    @DisplayName("lexical_list_with_functions: Should store any value with the functions that read and write its position")
    void withFunctions() {
        var written = new StringBuilder();
        var rows = new LexicalList<Integer, Row>(specSystem(), Row::id, Row::position,
                (row, position) -> written.append(row.id()).append('=').append(position));
        assertTrue(rows.addLast(new Row(1, "")).isOk());
        assertEquals("1=" + positionAt(0), written.toString());
        assertThrows(NullPointerException.class, () -> new LexicalList<Integer, Row>(specSystem(), null, Row::position,
                (row, position) -> { }));
    }
}
