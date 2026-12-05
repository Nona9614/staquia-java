package nona.staquia;

import static nona.staquia.ListSupport.assertLexicalError;
import static nona.staquia.ListSupport.assertLinks;
import static nona.staquia.ListSupport.create;
import static nona.staquia.ListSupport.positions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Moving items: the port of the JavaScript list specs, with {@code move}, {@code moveAfter} and {@code moveBefore} for
 * the neighbors ({@code null} is no neighbor).
 */
class ListMoveTest {

    @Test
    @DisplayName("lexical_list_move_missing: Should fail to move an item that does not exist")
    void missing() {
        var items = create(1, 2);
        assertLexicalError(items.move(3, 1, 2), LexicalError.Kind.NOT_FOUND);
        assertLinks(items, 1, 2);
    }

    @Test
    @DisplayName("lexical_list_move_missing_neighbor: Should fail to move when a provided neighbor does not exist")
    void missingNeighbor() {
        var items = create(1, 2, 3);
        assertLexicalError(items.move(1, 5, 6), LexicalError.Kind.NOT_FOUND);
        assertLexicalError(items.move(1, 3, 6), LexicalError.Kind.NOT_FOUND);
        assertLexicalError(items.move(3, 5, 1), LexicalError.Kind.NOT_FOUND);
        assertLinks(items, 1, 2, 3);
    }

    @Test
    @DisplayName("lexical_list_move_without_neighbors: Should fail to move without any neighbor, like JavaScript")
    void withoutNeighbors() {
        var items = create(1, 2);
        assertLexicalError(items.move(1, null, null), LexicalError.Kind.POSITION);
        assertLinks(items, 1, 2);
    }

    @Test
    @DisplayName("lexical_list_move_next_to_itself: Should fail to move an item next to itself")
    void nextToItself() {
        var items = create(1, 2, 3);
        assertLexicalError(items.move(2, 2, 3), LexicalError.Kind.NOT_ADJACENT);
        assertLexicalError(items.move(2, 1, 2), LexicalError.Kind.NOT_ADJACENT);
        assertLinks(items, 1, 2, 3);
    }

    @Test
    @DisplayName("lexical_list_move_not_adjacent: Should fail to move between two items that are not adjacent")
    void notAdjacent() {
        var items = create(1, 2, 3, 4);
        var before = positions(items);
        assertLexicalError(items.move(4, 1, 3), LexicalError.Kind.NOT_ADJACENT);
        assertLexicalError(items.move(1, 4, 2), LexicalError.Kind.NOT_ADJACENT);
        assertLexicalError(items.move(2, 3, 1), LexicalError.Kind.NOT_ADJACENT);
        assertLinks(items, 1, 2, 3, 4);
        assertEquals(before, positions(items));
    }

    @Test
    @DisplayName("lexical_list_move_single_neighbor_not_at_end: Should fail to move to an end when the single neighbor is not at that end")
    void singleNeighborNotAtEnd() {
        var items = create(1, 2, 3);
        assertLexicalError(items.moveAfter(3, 1), LexicalError.Kind.NOT_ADJACENT);
        assertLexicalError(items.moveBefore(1, 3), LexicalError.Kind.NOT_ADJACENT);
        assertLinks(items, 1, 2, 3);
    }

    @Test
    @DisplayName("lexical_list_move_adjacent_after_unlink: Should accept neighbors that are only adjacent once the item is unlinked")
    void adjacentAfterUnlink() {
        var items = create(1, 2, 3, 4);
        items.move(2, 3, 4).unwrap();
        assertLinks(items, 1, 3, 2, 4);
        var other = create(1, 2, 3);
        other.moveAfter(1, 3).unwrap();
        assertLinks(other, 2, 3, 1);
    }

    @Test
    @DisplayName("lexical_list_move_same_place: Should not change anything when moving an item to its current place")
    void samePlace() {
        var items = create(1, 2, 3);
        var position = items.find(2).orElseThrow().position().toString();
        items.move(2, 1, 3).unwrap();
        items.moveBefore(1, 2).unwrap();
        items.moveAfter(3, 2).unwrap();
        assertEquals(position, items.find(2).orElseThrow().position().toString());
        assertLinks(items, 1, 2, 3);
    }

    @Test
    @DisplayName("lexical_list_move_last_to_front: Should move the last item to the front")
    void lastToFront() {
        var items = create(1, 2, 3);
        var item = items.moveBefore(3, 1).unwrap();
        assertNull(item.previous());
        assertEquals(1, item.next().id());
        assertLinks(items, 3, 1, 2);
    }

    @Test
    @DisplayName("lexical_list_move_first_to_end: Should move the first item to the end")
    void firstToEnd() {
        var items = create(1, 2, 3);
        var item = items.moveAfter(1, 3).unwrap();
        assertEquals(3, item.previous().id());
        assertNull(item.next());
        assertLinks(items, 2, 3, 1);
    }

    @ParameterizedTest(name = "lexical_list_move_to_middle: Should move the first or the last item between two others ({0})")
    @CsvSource({"1, 2, 3, 2, 1, 3", "3, 1, 2, 1, 3, 2"})
    void toMiddle(int id, int after, int before, int first, int second, int third) {
        var items = create(1, 2, 3);
        items.move(id, after, before).unwrap();
        assertLinks(items, first, second, third);
    }

    @Test
    @DisplayName("lexical_list_move_swap_pair: Should swap two items in a list of two")
    void swapPair() {
        var items = create(1, 2);
        items.moveBefore(2, 1).unwrap();
        assertLinks(items, 2, 1);
        items.moveAfter(2, 1).unwrap();
        assertLinks(items, 1, 2);
    }

    @Test
    @DisplayName("lexical_list_move_many: Should keep the list consistent after many consecutive moves")
    void many() {
        var items = create(1, 2, 3, 4, 5);
        var expected = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        Integer[][] moves = {{5, null, 1}, {1, 4, null}, {3, 5, 2}, {2, null, 5}, {4, 5, 3}, {1, 2, 5}};
        for (var move : moves) {
            items.move(move[0], move[1], move[2]).unwrap();
            expected.remove(move[0]);
            expected.add(move[1] == null ? 0 : expected.indexOf(move[1]) + 1, move[0]);
            assertLinks(items, expected.stream().mapToInt(Integer::intValue).toArray());
        }
    }

    @Test
    @DisplayName("lexical_list_move_same_gap: Should insert repeatedly at the same gap without breaking the order")
    void sameGap() {
        var expected = new ArrayList<>(IntStream.rangeClosed(1, 12).boxed().toList());
        var items = create(expected.stream().mapToInt(Integer::intValue).toArray());
        for (var i = 0; i < 10; i++) {
            var lastId = items.last().orElseThrow().value().getId();
            items.move(lastId, expected.get(0), expected.get(1)).unwrap();
            expected.remove(lastId);
            expected.add(1, lastId);
            assertLinks(items, expected.stream().mapToInt(Integer::intValue).toArray());
        }
    }

    @Test
    @DisplayName("lexical_list_move_keeps_selection: Should keep the selection pointing to the moved item")
    void keepsSelection() {
        var items = create(1, 2, 3);
        items.select(1);
        items.moveAfter(1, 3).unwrap();
        assertSame(items.last().orElseThrow(), items.selected().orElseThrow());
    }
}
