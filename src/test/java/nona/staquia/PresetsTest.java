package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The presets, the noise defaults and the room check. */
class PresetsTest {

    private static Stream<Staquia> presets() {
        return Stream.of(Staquia.defaults(), Staquia.alphabet(), Staquia.ascii(), Staquia.urlSafe(), Staquia.base36());
    }

    @Test
    @DisplayName("staquia_presets_start: Should create the start position of every preset")
    void start() {
        var summary = presets().map(Staquia::deterministic)
                .map(sut -> sut.info().base() + " " + sut.start().unwrap()).toList();
        assertEquals(List.of("1027 ʰʰʰʰʰ!", "27 mmmmm!", "90 PPPPP!", "64 VVVVV-", "36 iiiii0"), summary);
    }

    @Test
    @DisplayName("staquia_presets_lengths: Should give every preset ln 5, lz 20 and a threshold of 0.15")
    void lengths() {
        presets().map(Staquia::info).forEach(info -> assertEquals("5 20 25 0.15 22",
                info.ln() + " " + info.lz() + " " + info.maxLength() + " " + info.threshold() + " "
                        + info.thresholdLength()));
        assertEquals(Preset.LN + Preset.LZ, Staquia.alphabet().info().maxLength());
    }

    @Test
    @DisplayName("noise_defaults: Should use low noise in the presets and the default system, and none in create")
    void noiseDefaults() {
        presets().forEach(preset -> assertEquals(Noise.LOW, preset.info().noise()));
        assertEquals(Noise.OFF, Staquia.create('!', 'a', 'z', 5, 15, 0.15).info().noise());
        assertEquals(Noise.OFF, Staquia.fromCharacters("0bcdfghjklmnpqrstvwxyz", 3, 8, 0.1).info().noise());
        for (var system : List.of(Staquia.defaults(Noise.OFF), Staquia.alphabet(Noise.OFF), Staquia.ascii(Noise.OFF),
                Staquia.urlSafe(Noise.OFF), Staquia.base36(Noise.OFF))) {
            assertEquals(Noise.OFF, system.info().noise());
        }
        assertEquals(Noise.HIGH, Staquia.ascii(Noise.HIGH).info().noise());
    }

    @Test
    @DisplayName("presets_take_overrides: Should change the lengths and the noise of a preset")
    void takeOverrides() {
        var sut = Preset.URL_SAFE.create(6, Preset.LZ, Preset.THRESHOLD, Noise.OFF);
        assertEquals(6, sut.info().ln());
        assertEquals(Noise.OFF, sut.info().noise());
        assertEquals("VVVVVV-", sut.start().unwrap().toString());
        assertFalse(sut.owns(Preset.URL_SAFE.create(Noise.OFF).start().unwrap()));
        assertThrows(CreateException.class, () -> Preset.ALPHABET.create(0, Preset.LZ, Preset.THRESHOLD, Noise.LOW));
    }

    @Test
    @DisplayName("staquia_presets_consecutive_set: Should store a set of consecutive characters as a range")
    void consecutiveSet() {
        var letters = "!" + IntStream.rangeClosed('a', 'z').mapToObj(code -> String.valueOf((char) code))
                .collect(Collectors.joining());
        var sut = Staquia.fromCharacters(letters, 5, 20, 0.15);
        assertEquals(Optional.empty(), sut.info().characters());
        assertEquals(Staquia.alphabet(Noise.OFF), sut);
        var position = Staquia.alphabet(Noise.OFF).start().unwrap();
        assertTrue(sut.owns(position));
        assertEquals("mmmmn!", sut.next(position).unwrap().toString());
    }

    @Test
    @DisplayName("systems_print_their_configuration: Should print the configuration of a system")
    void printTheirConfiguration() {
        assertEquals("Staquia[zero='!', first='a', last='z', ln=5, lz=20, threshold=0.15, noise=LOW]",
                Staquia.alphabet().toString());
        assertTrue(Preset.BASE36.create(Noise.OFF).toString()
                .startsWith("Staquia[characters=\"0123456789abcdefghijklmnopqrstuvwxyz\""));
        assertEquals('ʰ', Staquia.defaults().info().middle());
        assertEquals(2, Set.of(Staquia.ascii(), Preset.ASCII.create(Noise.HIGH)).size());
        assertEquals(Staquia.ascii(), Staquia.ascii());
        assertEquals(Staquia.ascii().hashCode(), Staquia.ascii().hashCode());
        assertNotEquals(Staquia.ascii(), Preset.ASCII.create(Noise.HIGH));
    }

    @ParameterizedTest(name = "stack_room_agrees_with_next: stackRoom(count) fails exactly when the count - 1 calls to next from start fail ({0}-{1}, ln {2})")
    @CsvSource({"a, a, 1", "a, c, 1", "a, c, 2", "a, d, 2", "a, z, 2", "a, b, 3"})
    void stackRoomAgreesWithNext(char first, char last, int ln) {
        var sut = Staquia.create('!', first, last, ln, 3, 0.0);
        var room = 0;
        var position = sut.start().unwrap();
        SystemOverflowError edge;
        while (true) {
            room++;
            var result = sut.next(position);
            if (result.isErr()) {
                edge = (SystemOverflowError) result.error();
                break;
            }
            position = result.value();
        }
        for (var count : new int[] {0, 1, Math.max(room - 1, 0), room, room + 1, room + 10, Integer.MAX_VALUE}) {
            var error = sut.stackRoom(count);
            if (count <= room) {
                assertEquals(Optional.empty(), error);
            } else {
                assertTrue(error.isPresent());
                assertEquals(edge.position().toString(), error.get().position().toString());
                assertEquals(edge.direction(), error.get().direction());
            }
        }
    }

    @Test
    @DisplayName("spread_between_two_positions: Should spread positions evenly between two others")
    void spreadBetweenTwoPositions() {
        var sut = Staquia.alphabet(Noise.OFF);
        var left = sut.forge("mmmmm").unwrap();
        var right = sut.forge("mmmmn").unwrap();
        var texts = sut.spread(left, right, 3).orElseThrow().stream().map(Position::toString).toList();
        assertEquals(texts.stream().sorted().toList(), texts);
        assertTrue(left.toString().compareTo(texts.get(0)) < 0);
        assertTrue(texts.get(texts.size() - 1).compareTo(right.toString()) < 0);
        assertEquals(Optional.empty(), sut.spread(left, right, 10_000));
    }
}
