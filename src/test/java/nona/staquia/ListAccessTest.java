package nona.staquia;

import static nona.staquia.ListSupport.assertLexicalError;
import static nona.staquia.ListSupport.assertLinks;
import static nona.staquia.ListSupport.create;
import static nona.staquia.ListSupport.positionAt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import nona.staquia.ListSupport.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Finding, selecting, indexing and deleting: the port of the JavaScript list specs. */
class ListAccessTest {

    @Test
    @DisplayName("lexical_list_find: Should find existing items and return empty for missing ones")
    void find() {
        var items = create(1, 2, 3);
        assertEquals(2, items.find(2).orElseThrow().id());
        assertTrue(items.find(4).isEmpty());
        assertTrue(items.contains(2));
        assertFalse(items.contains(4));
        assertFalse(items.contains(null));
    }

    @Test
    @DisplayName("lexical_list_select: Should select an item and clear the selection with a missing id")
    void select() {
        var items = create(1, 2, 3);
        assertTrue(items.select(2));
        assertEquals(2, items.selected().orElseThrow().id());
        assertFalse(items.select(4));
        assertTrue(items.selected().isEmpty());
        items.select(1);
        items.deselect();
        assertTrue(items.selected().isEmpty());
    }

    @Test
    @DisplayName("lexical_list_at: Should return the item at the given index")
    void at() {
        var items = create(10, 20, 30);
        assertEquals(List.of(10, 20, 30), IntStream.range(0, 3).mapToObj(i -> items.get(i).id()).toList());
        assertThrows(IndexOutOfBoundsException.class, () -> items.get(3));
        assertThrows(IndexOutOfBoundsException.class, () -> items.get(-1));
    }

    @Test
    @DisplayName("lexical_list_delete_missing: Should fail to delete an item that does not exist")
    void deleteMissing() {
        var items = create(1, 2);
        assertLexicalError(items.remove(3), LexicalError.Kind.NOT_FOUND);
        assertLinks(items, 1, 2);
    }

    private static Stream<Arguments> deletions() {
        return Stream.of(
                Arguments.of(new int[] {1}, 1, new int[] {}),
                Arguments.of(new int[] {1, 2, 3}, 1, new int[] {2, 3}),
                Arguments.of(new int[] {1, 2, 3}, 3, new int[] {1, 2}),
                Arguments.of(new int[] {1, 2, 3}, 2, new int[] {1, 3}));
    }

    @ParameterizedTest(name = "lexical_list_delete: Should delete the only, the first, the last and a middle item ({1})")
    @MethodSource("deletions")
    void delete(int[] ids, int removed, int[] remaining) {
        var items = create(ids);
        assertEquals(removed, items.remove(removed).unwrap().getId());
        assertLinks(items, remaining);
    }

    @Test
    @DisplayName("lexical_list_delete_all: Should delete every item one by one")
    void deleteAll() {
        var items = create(1, 2, 3, 4, 5);
        var remaining = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        for (var id : new int[] {3, 1, 5, 2, 4}) {
            items.remove(id).unwrap();
            remaining.remove(Integer.valueOf(id));
            assertLinks(items, remaining.stream().mapToInt(Integer::intValue).toArray());
        }
    }

    @Test
    @DisplayName("lexical_list_delete_twice: Should not delete the same item twice")
    void deleteTwice() {
        var items = create(1, 2);
        items.remove(1).unwrap();
        assertLexicalError(items.remove(1), LexicalError.Kind.NOT_FOUND);
        assertLinks(items, 2);
    }

    @Test
    @DisplayName("lexical_list_delete_clears_the_selection")
    void deleteClearsTheSelection() {
        var items = create(1, 2);
        items.select(1);
        items.remove(1).unwrap();
        assertTrue(items.selected().isEmpty());
    }

    @Test
    @DisplayName("lexical_list_push_after_delete: Should keep appending after the new last item once the tail is deleted")
    void pushAfterDelete() {
        var items = create(1, 2, 3);
        items.remove(3).unwrap();
        assertEquals(positionAt(2), items.addLast(new Value(4)).unwrap().position().toString());
        assertLinks(items, 1, 2, 4);
    }

    @Test
    @DisplayName("lexical_list_push_after_emptied: Should accept new items after the list was emptied")
    void pushAfterEmptied() {
        var items = create(1, 2);
        items.remove(1).unwrap();
        items.remove(2).unwrap();
        items.addLast(new Value(3)).unwrap();
        items.addLast(new Value(4)).unwrap();
        assertLinks(items, 3, 4);
    }
}
