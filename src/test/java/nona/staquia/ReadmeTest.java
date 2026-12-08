package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Every Java example of the README, as written there (only the output is asserted), so the documentation can't drift
 * from the API. The JPA entity is the only one left out: it needs the Jakarta Persistence annotations.
 */
class ReadmeTest {
    private final StringBuilder out = new StringBuilder();

    /** The {@code System.out.println} of the examples. */
    private void println(Object line) {
        out.append(line).append('\n');
    }

    private String printed() {
        var text = out.toString().trim();
        out.setLength(0);
        return text;
    }

    public static final class TaskRow implements Positioned<Integer> {
        private final int id;
        private final String title;
        private String position = "";

        public TaskRow(int id, String title) {
            this.id = id;
            this.title = title;
        }

        @Override public Integer getId() { return id; }
        public String getTitle() { return title; }
        @Override public String getPosition() { return position; }
        @Override public void setPosition(String position) { this.position = position; }
    }

    @Test
    @DisplayName("readme_quick_start")
    void quickStart() {
        LexicalList<Integer, TaskRow> tasks = LexicalList.of(Staquia.alphabet());

        for (var row : List.of(new TaskRow(1, "Write"), new TaskRow(2, "Review"), new TaskRow(3, "Publish"))) {
            var added = tasks.addLast(row);
            if (added.isErr()) println(added.error().message());
        }

        var moved = tasks.move(3, 1, 2);
        if (moved.isOk())
            println(moved.value().value().getTitle() + " is the only row to save");
        else
            println(moved.error().message());

        tasks.forEach(item -> println(item.value().getPosition() + " " + item.value().getTitle()));

        var lines = printed().split("\n");
        assertEquals("Publish is the only row to save", lines[0]);
        assertEquals(List.of("Write", "Publish", "Review"),
                List.of(lines).subList(1, 4).stream().map(line -> line.split(" ")[1]).toList());
        assertEquals(List.of(1, 3, 2), tasks.stream().map(LexicalItem::id).toList());
    }

    @Test
    @DisplayName("readme_creating_a_system")
    void creatingASystem() {
        var alphabet = Staquia.create('!', 'a', 'z', 5, 15, 0.15);
        var info = alphabet.info();
        println(info.base() + " " + info.maxLength() + " " + info.thresholdLength());
        assertEquals("27 20 17", printed());
    }

    record Settings(int ln, int lz) {
    }

    private Staquia used;

    private void useSystem(Staquia system) {
        used = system;
    }

    @Test
    @DisplayName("readme_try_create")
    void tryCreate() {
        var settings = new Settings(0, 15);
        var created = Staquia.tryCreate('!', 'a', 'z', settings.ln(), settings.lz(), 0.15, Noise.OFF);
        if (created.isOk()) useSystem(created.value());
        else println(created.error().message());
        assertEquals("The lengths must be ln >= 1, lz >= 1 and ln + lz <= 32 (got ln = 0, lz = 15).", printed());
        assertEquals(null, used);
    }

    @Test
    @DisplayName("readme_presets")
    void presets() {
        var noVowels = Staquia.fromCharacters("0bcdfghjklmnpqrstvwxyz", 5, 15, 0.15);
        assertEquals(22, noVowels.info().base());
        assertEquals(6, Preset.URL_SAFE.create(6, 20, 0.15, Noise.HIGH).info().ln());
    }

    @Test
    @DisplayName("readme_positions")
    void positions() {
        var system = Staquia.create('!', 'a', 'z', 5, 15, 0.15);

        var start = system.start().expect("a new system has room to start");
        var after = system.next(start).expect("the start has a next value");
        var core = system.core(start, after);
        println(core.isOk() ? start + " " + core.value() + " " + after : core.error().message());

        var forged = system.forge("xy");
        println(forged.isOk() ? forged.value().toString() : forged.error().message());

        assertEquals("mmmmm! mmmmmn mmmmn!\nxy!!!!", printed());
    }

    @Test
    @DisplayName("readme_results_and_errors")
    void resultsAndErrors() {
        var system = Staquia.create('!', 'a', 'z', 5, 15, 0.15);
        var result = system.forge("abC");
        String message;
        if (result.isOk()) message = "valid " + result.value();
        else if (result.error() instanceof InvalidCharacterError invalid) message = "not a digit at " + invalid.index();
        else message = result.error().message();
        println(message);

        var stored = system.forge("m".repeat(17));
        var position = stored.isOk() ? stored.value()
                : stored.error() instanceof ThresholdReachedError warning ? warning.position() : null;

        assertEquals("not a digit at 2", printed());
        assertNotNull(position);
    }

    @Test
    @DisplayName("readme_result_helpers")
    void resultHelpers() {
        var system = Staquia.create('!', 'a', 'z', 5, 15, 0.15);
        var second = system.start().flatMap(system::next); // stops at the first error
        println(second.map(Position::toString).orElse("none"));

        var last = system.forge("zzzzz").unwrap();
        println(system.next(last).isErrAnd(SystemOverflowError.class::isInstance));

        assertEquals("mmmmn!\ntrue", printed());
    }

    record Card(long id, String position) {
    }

    private final List<LexicalItem<Long, Card>> saved = new ArrayList<>();

    private void saveAll(List<LexicalItem<Long, Card>> items) {
        saved.addAll(items);
    }

    @Test
    @DisplayName("readme_lexical_list")
    void lexicalList() {
        var cards = new HashMap<Long, String>();
        var list = new LexicalList<Long, Card>(
                Staquia.ascii(),
                Card::id,
                Card::position,
                (card, position) -> cards.put(card.id(), position));

        // Fills one gap until it is full, then the README's repair and retry
        for (var i = 1L; i <= 40; i++) {
            list.addLast(new Card(i, "")).unwrap();
        }
        Long after = 10L;
        Long before = 11L;
        Long id = 1000L;
        for (; ; id++) {
            list.addLast(new Card(id, "")).unwrap();
            if (list.move(id, after, before).isErr()) {
                break;
            }
            after = id;
        }

        var result = list.move(id, after, before);
        if (result.isErr() && result.error().kind() == LexicalError.Kind.POSITION) {
            var repaired = list.repair(after);
            if (repaired.isOk()) {
                saveAll(repaired.value());
                result = list.move(id, after, before);
            }
        }

        assertTrue(result.isOk());
        assertTrue(!saved.isEmpty() && saved.size() <= 17);
        list.forEach(item -> assertEquals(item.position().toString(), cards.get(item.id())));
    }

    @Test
    @DisplayName("readme_noise")
    void noise() {
        var noisy = Staquia.defaults(Noise.HIGH);
        println(noisy.start().unwrap().length());
        assertEquals("7", printed());
    }

    public static final class Ordering {
        private final Forger forger;

        public Ordering(Forger forger) { this.forger = forger; }

        public Optional<String> between(Position before, Position after) {
            return forger.core(before, after).toOptional().map(Position::toString);
        }
    }

    @Test
    @DisplayName("readme_interfaces")
    void interfaces() {
        var system = Staquia.alphabet(Noise.OFF);
        var start = system.start().unwrap();
        assertEquals(Optional.of("mmmmmn"), new Ordering(system).between(start, system.next(start).unwrap()));
    }
}
