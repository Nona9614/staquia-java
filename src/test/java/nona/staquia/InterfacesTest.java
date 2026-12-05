package nona.staquia;

import static nona.staquia.ListSupport.newList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import nona.staquia.ListSupport.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The library through its interfaces only: a system as {@link Forger}, {@link Spacer}, {@link OverflowVerifier} and
 * {@link ConfigurableNoise}, and a list as its reader, editor and spacer, so code can depend on them and swap the
 * implementation.
 */
class InterfacesTest {

    /** A decorator: counts the positions created and delegates to any forger. */
    private static final class CountingForger implements Forger {
        private final Forger inner;
        private int created;

        CountingForger(Forger inner) {
            this.inner = inner;
        }

        @Override
        public Result<Position, PositionError> start() {
            return count(inner.start());
        }

        @Override
        public Result<Position, PositionError> next(Position reference) {
            return count(inner.next(reference));
        }

        @Override
        public Result<Position, PositionError> previous(Position reference) {
            return count(inner.previous(reference));
        }

        @Override
        public Result<Position, PositionError> core(Position before, Position after) {
            return count(inner.core(before, after));
        }

        @Override
        public Result<Position, PositionError> forge(String text) {
            return inner.forge(text);
        }

        @Override
        public Result<Position, PositionError> fromDigits(List<Integer> digits) {
            return inner.fromDigits(digits);
        }

        private Result<Position, PositionError> count(Result<Position, PositionError> result) {
            created++;
            return result;
        }
    }

    @Test
    @DisplayName("Should create the same positions through Forger as through the system")
    void forger() {
        var forger = new CountingForger(Staquia.alphabet(Noise.OFF));
        var start = forger.start().unwrap();
        var next = forger.next(start).unwrap();
        assertEquals(List.of("mmmmm!", "mmmmn!", "mmmmmn"),
                Stream.of(start, next, forger.core(start, next).unwrap()).map(Position::toString).toList());
        assertEquals(3, forger.created);
        assertEquals(start, forger.forge("mmmmm").unwrap());
        assertEquals(next, forger.fromDigits(next.digits()).unwrap());
    }

    @Test
    @DisplayName("Should spread and verify positions through Spacer and OverflowVerifier")
    void spacerAndVerifier() {
        var system = Staquia.alphabet(Noise.OFF);
        Spacer spacer = system;
        OverflowVerifier verifier = system;
        var start = system.start().unwrap();
        assertEquals(3, spacer.spread(start, system.next(start).unwrap(), 3).orElseThrow().size());
        assertEquals(Optional.empty(), spacer.stackRoom(10));
        assertFalse(verifier.hasOverflow(start));
        assertFalse(verifier.isThresholdReached(start));
    }

    @Test
    @DisplayName("Should turn the noise off and on through ConfigurableNoise, reusing the deterministic system")
    void configurableNoise() {
        ConfigurableNoise<Staquia> noisy = Staquia.alphabet();
        var deterministic = noisy.deterministic();
        assertFalse(noisy.isDeterministic());
        assertTrue(deterministic.isDeterministic());
        assertSame(deterministic, noisy.deterministic());
        assertFalse(deterministic.noisy().isDeterministic());
        assertEquals(noisy, deterministic);
    }

    @Test
    @DisplayName("Should edit, read and space a list through its interfaces")
    void list() {
        var list = newList();
        ListEditor<Integer, Value> editor = list;
        ListReader<Integer, Value> reader = list;
        ListSpacer<Integer, Value> spacer = list;
        editor.addLast(new Value(1)).unwrap();
        editor.addLast(new Value(2)).unwrap();
        editor.addFirst(new Value(0)).unwrap();
        editor.moveAfter(0, 2).unwrap();
        assertEquals(List.of(1, 2, 0), reader.stream().map(LexicalItem::id).toList());
        assertTrue(reader.contains(2));
        assertEquals(0, reader.last().orElseThrow().id());
        spacer.rebalance().unwrap();
        assertEquals(List.of(1, 2, 0), StreamSupport.stream(reader.spliterator(), false).map(LexicalItem::id).toList());
        var positions = reader.stream().map(LexicalItem::position).toList();
        assertEquals(positions.stream().sorted().toList(), positions);
    }
}
