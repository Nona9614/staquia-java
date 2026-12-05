package nona.staquia;

import static nona.staquia.Systems.assertBefore;
import static nona.staquia.Systems.assertInvalid;
import static nona.staquia.Systems.forge;
import static nona.staquia.Systems.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Forging and comparing positions: the port of the JavaScript {@code integration-tests/staquia} forge specs. */
class ForgeTest {

    @ParameterizedTest(name = "staquia_forge_pads: Should pad a short string to the right with zeroes ({0})")
    @CsvSource({"abc, abc!!", "xy, xy!!!", "b, b!!!!"})
    void pads(String text, String expected) {
        assertEquals(expected, forge(text).toString());
    }

    @Test
    @DisplayName("staquia_forge_keeps_order: Should keep the string order of the forged strings")
    void keepsOrder() {
        var positions = Stream.of("abc", "abcs", "b", "bbbb", "mmmm!m", "mmmma", "xy", "zzzz").map(Systems::forge)
                .toList();
        for (var i = 1; i < positions.size(); i++) {
            assertBefore(positions.get(i - 1), positions.get(i));
        }
    }

    @Test
    @DisplayName("staquia_forge_round_trip: Should forge back the same position from its string representation")
    void roundTrip() {
        var sut = specSystem();
        var start = sut.start().unwrap();
        var following = sut.next(start).unwrap();
        for (var position : new Position[] {start, following, sut.previous(start).unwrap(),
            sut.core(start, following).unwrap()}) {
            var forged = sut.forge(position.toString()).unwrap();
            assertEquals(position.toString(), forged.toString());
            assertEquals(position, forged);
        }
    }

    @ParameterizedTest(name = "staquia_forge_rejects: Should reject the characters that are not digits ({0})")
    @CsvSource(delimiter = '|', value = {
        "¼¼¼¼¿!|0", // rejects_foreign_characters: from another system
        "abcD|3", // rejects_foreign_characters: uppercase is below 'a'
        "ab{c|2", // rejects_foreign_characters: right after the last character
        "mmmm!m😀|6", // rejects_foreign_characters: outside the Basic Multilingual Plane
        "a\"aa|1", // rejects_characters_between_zero_and_first
        "aa`a|2", // rejects_characters_between_zero_and_first
        "aaa0|3", // rejects_characters_between_zero_and_first
    })
    void rejects(String text, int index) {
        assertInvalid(text, index);
    }

    @Test
    @DisplayName("staquia_forge_accepts_edge_characters: Should accept the zero, the first and the last characters")
    void acceptsEdgeCharacters() {
        assertEquals("!azz!a", forge("!azz!a").toString());
    }

    @Test
    @DisplayName("staquia_compare_different_z_lengths: Should compare positions with different z lengths by their string order")
    void compareDifferentZLengths() {
        assertBefore(forge("mmmm!m"), forge("mmmma"));
        assertBefore(forge("mmmm!"), forge("mmmm!m"));
        assertBefore(forge("mmmma"), forge("mmmmaa"));
        assertBefore(forge("mmmm!z"), forge("mmmma!"));
    }

    @Test
    @DisplayName("staquia_compare_trailing_zeroes: Should consider trailing zeroes as equal positions")
    void compareTrailingZeroes() {
        assertEquals(forge("mmmma"), forge("mmmma!!"));
        assertEquals(forge("mmmma").hashCode(), forge("mmmma!!").hashCode());
    }
}
