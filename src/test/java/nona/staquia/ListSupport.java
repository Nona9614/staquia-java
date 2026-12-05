package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

/**
 * Helpers of the list tests: the port of the list support of the other languages (the JavaScript list specs). Tests
 * unwrap results freely: a failure there is a failed test.
 */
final class ListSupport {
    private ListSupport() {
    }

    /** A row of the list tests. */
    static final class Value implements Positioned<Integer> {
        private final Integer id;
        private String position;

        Value(int id) {
            this(id, "");
        }

        Value(int id, String position) {
            this.id = id;
            this.position = position;
        }

        @Override
        public Integer getId() {
            return id;
        }

        @Override
        public String getPosition() {
            return position;
        }

        @Override
        public void setPosition(String position) {
            this.position = position;
        }
    }

    /** A row whose id can be null, for the invalid id tests. */
    static final class Named implements Positioned<String> {
        private final String id;
        private String position = "";

        Named(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public String getPosition() {
            return position;
        }

        @Override
        public void setPosition(String position) {
            this.position = position;
        }
    }

    static Staquia specSystem() {
        return Staquia.create('!', 'a', 'z', 4, 12, 0.15);
    }

    static LexicalList<Integer, Value> newList() {
        return LexicalList.of(specSystem());
    }

    static LexicalList<Integer, Value> create(int... ids) {
        var items = newList();
        for (var id : ids) {
            items.addLast(new Value(id)).unwrap();
        }
        return items;
    }

    /** {@return the position string {@code offset} places after {@code start}} */
    static String positionAt(int offset) {
        var sut = specSystem();
        var current = sut.start().unwrap();
        for (var i = 0; i < offset; i++) {
            current = sut.next(current).unwrap();
        }
        return current.toString();
    }

    static void assertLexicalError(Result<?, LexicalError> result, LexicalError.Kind expected) {
        assertTrue(result.isErr(), "A failure of type '" + expected + "' was expected but the operation succeeded.");
        assertEquals(expected, result.error().kind());
    }

    static List<String> positions(LexicalList<Integer, Value> items) {
        return items.stream().map(item -> item.position().toString()).toList();
    }

    static List<Integer> order(LexicalList<Integer, Value> items) {
        return items.stream().map(item -> item.value().getId()).toList();
    }

    static List<Integer> ids(int... ids) {
        return IntStream.of(ids).boxed().toList();
    }

    /** The links, the iteration in both directions, the indexes and the order of the positions agree. */
    static void assertLinks(LexicalList<Integer, Value> items, int... expected) {
        var ids = ids(expected);
        assertEquals(expected.length, items.size());
        if (expected.length == 0) {
            assertTrue(items.first().isEmpty());
            assertTrue(items.last().isEmpty());
            assertTrue(items.isEmpty());
            assertEquals(0, items.stream().count());
            return;
        }
        var first = items.first().orElseThrow();
        var last = items.last().orElseThrow();
        assertEquals(ids.get(0), first.id());
        assertEquals(ids.get(ids.size() - 1), last.id());
        assertNull(first.previous());
        assertNull(last.next());
        var forward = new ArrayList<Integer>();
        for (var walker = first; walker != null && forward.size() <= expected.length; walker = walker.next()) {
            forward.add(walker.id());
        }
        assertEquals(ids, forward);
        var backward = new ArrayList<Integer>();
        for (var walker = last; walker != null && backward.size() <= expected.length; walker = walker.previous()) {
            backward.add(walker.id());
        }
        Collections.reverse(backward);
        assertEquals(ids, backward);
        assertEquals(ids, items.stream().map(LexicalItem::id).toList());
        var reversed = new ArrayList<>(ids);
        Collections.reverse(reversed);
        assertEquals(reversed, StreamSupport.stream(items.reversed().spliterator(), false).map(LexicalItem::id).toList());
        for (var index = 0; index < expected.length; index++) {
            assertEquals(ids.get(index), items.get(index).id());
            assertSame(items.get(index), items.find(ids.get(index)).orElseThrow());
        }
        var every = items.stream().toList();
        every.forEach(item -> assertEquals(item.position().toString(), item.value().getPosition()));
        for (var i = 1; i < every.size(); i++) {
            assertTrue(every.get(i - 1).position().toString().compareTo(every.get(i).position().toString()) < 0);
            assertTrue(every.get(i - 1).position().isBefore(every.get(i).position()));
        }
    }

    /**
     * Moves new items into the gap after {@code anchor} until it is full. {@return the last item placed and the one
     * that failed}
     */
    static int[] exhaust(LexicalList<Integer, Value> items, int anchor, int following) {
        var previous = anchor;
        for (var id = 1000; id < 2000; id++) {
            items.addLast(new Value(id)).unwrap();
            var moved = items.move(id, previous, following);
            if (moved.isErr()) {
                assertEquals(LexicalError.Kind.POSITION, moved.error().kind());
                return new int[] {previous, id};
            }
            previous = id;
        }
        throw new IllegalStateException("The gap was never exhausted.");
    }

    /** mulberry32, the generator of the JavaScript tests. */
    static final class Mulberry32 {
        private int state;

        Mulberry32(int seed) {
            state = seed;
        }

        double next() {
            state += 0x6D2B79F5;
            var seed = state;
            var t = (seed ^ (seed >>> 15)) * (1 | seed);
            t = (t + ((t ^ (t >>> 7)) * (61 | t))) ^ t;
            return Integer.toUnsignedLong(t ^ (t >>> 14)) / 4294967296.0;
        }

        int pick(List<Integer> values) {
            return values.get((int) (next() * values.size()));
        }
    }
}
