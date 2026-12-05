package nona.staquia;

import static nona.staquia.ListSupport.assertLexicalError;
import static nona.staquia.ListSupport.assertLinks;
import static nona.staquia.ListSupport.create;
import static nona.staquia.ListSupport.newList;
import static nona.staquia.ListSupport.positionAt;
import static nona.staquia.ListSupport.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import nona.staquia.ListSupport.Named;
import nona.staquia.ListSupport.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Loading rows: the port of the JavaScript {@code set} specs, with {@code setUntrusted} as {@code load(rows, true)}. */
class ListLoadTest {

    private static List<Integer> affectedIds(Result<List<LexicalItem<Integer, Value>>, LexicalError> result) {
        return result.unwrap().stream().map(LexicalItem::id).toList();
    }

    private static List<Value> values(Value... values) {
        return List.of(values);
    }

    @Test
    @DisplayName("lexical_list_set: Should build the list from an array of items")
    void set() {
        var items = newList();
        assertEquals(List.of(), affectedIds(items.load(values(new Value(1, "aaaa"), new Value(2, "bbbb"),
                new Value(3, "cccc")))));
        assertLinks(items, 1, 2, 3);
        assertEquals("bbbb!", items.find(2).orElseThrow().position().toString());
    }

    @Test
    @DisplayName("lexical_list_set_trusted_not_ordered: Should reject positions out of order keeping the current content")
    void trustedNotOrdered() {
        var items = create(1, 2);
        var rows = values(new Value(7, "aaaa"), new Value(8, "cccc"), new Value(9, "bbbb"));
        var result = items.load(rows);
        assertLexicalError(result, LexicalError.Kind.NOT_ORDERED);
        var message = result.error().message();
        assertTrue(message.contains("(index 2: id 9 \"bbbb\" is not after id 8 \"cccc\")"), message);
        assertTrue(message.contains("COLLATE \"C\""), message);
        assertLinks(items, 1, 2);
        assertEquals(List.of("aaaa", "cccc", "bbbb"), rows.stream().map(Value::getPosition).toList());
    }

    @Test
    @DisplayName("load_untrusted: Should be load(values, true)")
    void loadUntrusted() {
        var items = create(1);
        var rows = values(new Value(7, "cccc"), new Value(8, "aaaa"));
        assertTrue(items.loadUntrusted(rows).isOk());
        assertLinks(items, 8, 7);
    }

    @Test
    @DisplayName("lexical_list_set_trusted_equal: Should reject equal positions when trusted")
    void trustedEqual() {
        var items = create(1);
        assertLexicalError(items.load(values(new Value(7, "bbbb"), new Value(8, "bbbb!!"))),
                LexicalError.Kind.NOT_ORDERED);
        assertLinks(items, 1);
    }

    @ParameterizedTest(name = "lexical_list_set_trusted_invalid_position: Should reject empty or invalid positions when trusted ({0})")
    @ValueSource(strings = {"", "bbbbzzzzzzzzzz", "¼¼¼¼¿!"})
    void trustedInvalidPosition(String stored) {
        var items = create(1);
        var rows = values(new Value(7, "aaaa"), new Value(8, stored));
        assertLexicalError(items.load(rows), LexicalError.Kind.POSITION);
        assertLinks(items, 1);
        assertEquals("aaaa", rows.get(0).getPosition());
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_foreign_characters: Should repair positions with characters of another system")
    void untrustedForeignCharacters() {
        var items = newList();
        assertEquals(List.of(1, 3), affectedIds(items.load(values(new Value(1, "¼¼¼¼¼!"), new Value(2, "bbbb"),
                new Value(3, "aaAa")), true)));
        assertLinks(items, 2, 1, 3);
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_sorted: Should not affect any item on sorted untrusted input")
    void untrustedSorted() {
        var items = newList();
        assertEquals(List.of(), affectedIds(items.load(values(new Value(1, "aaaa"), new Value(2, "bbbb")), true)));
        assertLinks(items, 1, 2);
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_out_of_order: Should sort untrusted input by position without changing any position")
    void untrustedOutOfOrder() {
        var items = newList();
        assertEquals(List.of(), affectedIds(items.load(values(new Value(1, "cccc"), new Value(2, "aaaa"),
                new Value(3, "dddd"), new Value(4, "bbbb")), true)));
        assertLinks(items, 2, 4, 1, 3);
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_equal: Should keep the first equal position and repair the others right after it")
    void untrustedEqual() {
        var items = newList();
        var rows = values(new Value(1, "aaaa"), new Value(2, "bbbb"), new Value(3, "bbbb"), new Value(4, "bbbb!!"),
                new Value(5, "cccc"));
        var affected = items.load(rows, true).unwrap();
        assertEquals(List.of(3, 4), affected.stream().map(LexicalItem::id).toList());
        affected.forEach(item -> assertEquals(item.position().toString(), item.value().getPosition()));
        assertLinks(items, 1, 2, 3, 4, 5);
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_missing_positions: Should append empty and invalid positions at the end in the incoming order")
    void untrustedMissingPositions() {
        var items = newList();
        assertEquals(List.of(1, 3), affectedIds(items.load(values(new Value(1, ""), new Value(2, "bbbb"),
                new Value(3, "bbbbzzzzzzzzzz"), new Value(4, "aaaa")), true)));
        assertLinks(items, 4, 2, 1, 3);
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_no_positions: Should give positions from the start when none is valid")
    void untrustedNoPositions() {
        var items = newList();
        assertEquals(List.of(1, 2, 3), affectedIds(items.load(values(new Value(1), new Value(2), new Value(3)), true)));
        assertLinks(items, 1, 2, 3);
        assertEquals(positionAt(0), items.first().orElseThrow().position().toString());
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_many_equal: Should repair many equal positions keeping them short")
    void untrustedManyEqual() {
        var rows = new ArrayList<>(IntStream.range(0, 31).mapToObj(i -> new Value(i, "bbbb")).toList());
        rows.add(new Value(31, "bbbc"));
        var items = newList();
        assertEquals(30, items.load(rows, true).unwrap().size());
        assertLinks(items, rows.stream().mapToInt(Value::getId).toArray());
    }

    @Test
    @DisplayName("lexical_list_set_untrusted_respace: Should space every position again when there is no room to repair")
    void untrustedRespace() {
        var items = newList();
        assertEquals(List.of(1, 2), affectedIds(items.load(values(new Value(1, "zzzz"), new Value(2, "zzzz")), true)));
        assertLinks(items, 1, 2);
        assertEquals(positionAt(0), items.first().orElseThrow().position().toString());
    }

    @Test
    @DisplayName("lexical_list_set_invalid_ids: Should reject invalid or duplicated ids, trusted or not")
    void invalidIds() {
        var items = create(1, 2);
        assertLexicalError(items.load(values(new Value(7, "aaaa"), new Value(7, "bbbb"))),
                LexicalError.Kind.DUPLICATE_ID);
        assertLexicalError(items.load(values(new Value(7, "aaaa"), new Value(7, "bbbb")), true),
                LexicalError.Kind.DUPLICATE_ID);
        assertLinks(items, 1, 2);
        LexicalList<String, Named> named = LexicalList.of(specSystem());
        assertLexicalError(named.load(List.of(new Named("a"), new Named(null)), true), LexicalError.Kind.INVALID_ID);
    }

    @Test
    @DisplayName("lexical_list_set_replaces: Should replace the previous content, also with an empty array")
    void replaces() {
        var items = create(1, 2, 3);
        items.select(1);
        items.load(values(new Value(7, "aaaa"), new Value(8, "bbbb"))).unwrap();
        assertLinks(items, 7, 8);
        assertFalse(items.contains(1));
        assertTrue(items.selected().isEmpty());
        items.load(List.of()).unwrap();
        assertLinks(items);
    }

    @Test
    @DisplayName("lexical_list_set_takes_any_iterable: A set or a stream works like a list")
    void takesAnyIterable() {
        var items = newList();
        items.load(Stream.of(new Value(1, "aaaa"), new Value(2, "bbbb"))::iterator).unwrap();
        assertLinks(items, 1, 2);
        items.load(Set.of(new Value(3, "cccc")), true).unwrap();
        assertLinks(items, 3);
    }

    @Test
    @DisplayName("lexical_list_set_then_mutate: Should allow push, delete and move after setting an array")
    void thenMutate() {
        var items = newList();
        items.load(values(new Value(1, "aaaa"), new Value(2, "bbbb"))).unwrap();
        items.addLast(new Value(3)).unwrap();
        assertLinks(items, 1, 2, 3);
        items.moveBefore(3, 1).unwrap();
        assertLinks(items, 3, 1, 2);
        items.remove(1).unwrap();
        assertLinks(items, 3, 2);
        items.clear();
        assertLinks(items);
    }
}
