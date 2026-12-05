package nona.staquia;

import static nona.staquia.Replay.affected;
import static nona.staquia.Replay.encode;
import static nona.staquia.Replay.fixtureSystem;
import static nona.staquia.Replay.integer;
import static nona.staquia.Replay.move;
import static nona.staquia.Replay.outcome;
import static nona.staquia.Replay.rows;
import static nona.staquia.Replay.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import nona.staquia.Replay.TaskRow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Replays the operations recorded with the JavaScript library: Java must create the same strings (or the same errors),
 * like the Rust, Python and C# libraries.
 */
class CrossLanguageTest {

    /** {@return a recorded position, also when it reached the threshold (it is still valid)} */
    private static Position parse(Staquia system, String text) {
        var result = system.forge(text);
        return result.isOk() ? result.value() : ((ThresholdReachedError) result.error()).position();
    }

    private static Result<Position, PositionError> replayPosition(Staquia system, String operation, String a,
            String b) {
        return switch (operation) {
            case "start" -> system.start();
            case "forge" -> system.forge(a);
            case "next" -> system.next(parse(system, a));
            case "previous" -> system.previous(parse(system, a));
            case "core" -> system.core(parse(system, a), parse(system, b));
            case "from" -> system.fromDigits(Arrays.stream(a.split(",")).mapToInt(Integer::parseInt).toArray());
            case "mismatch" -> system.core(parse(system, a), fixtureSystem(b).start().unwrap());
            default -> throw new IllegalArgumentException(operation);
        };
    }

    private static void assertNoFailures(List<String> failures, int total, int limit) {
        assertTrue(failures.isEmpty(), failures.size() + " of " + total + " differ:\n"
                + String.join("\n", failures.subList(0, Math.min(limit, failures.size()))));
    }

    @Test
    @DisplayName("positions_match_javascript: Every position of positions.tsv is the same string as in JavaScript")
    void positionsMatchJavaScript() {
        var systems = new HashMap<String, Staquia>();
        var failures = new ArrayList<String>();
        var total = 0;
        for (var row : rows("positions.tsv")) {
            total++;
            var system = systems.computeIfAbsent(row[0], Replay::fixtureSystem);
            var actual = encode(replayPosition(system, row[1], row[2], row[3]));
            if (!actual.equals(row[4])) {
                failures.add("line " + total + ": system " + row[0] + " " + row[1] + "('" + row[2] + "', '" + row[3]
                        + "') = '" + actual + "', JS '" + row[4] + "'");
            }
        }
        assertNoFailures(failures, total, 20);
        assertEquals(33_229, total);
    }

    @Test
    @DisplayName("lists_match_javascript: Every list operation of list.tsv gives the same result and state as in JavaScript")
    void listsMatchJavaScript() {
        var failures = new ArrayList<String>();
        var total = 0;
        var current = "";
        LexicalList<Integer, TaskRow> items = LexicalList.of(Staquia.defaults());
        for (var row : rows("list.tsv")) {
            String index = row[0];
            String scenario = row[1];
            String operation = row[2];
            String arguments = row[3];
            if (!current.equals(index + "/" + scenario)) {
                current = index + "/" + scenario;
                items = LexicalList.of(fixtureSystem(index));
            }
            total++;
            var result = switch (operation) {
                case "push" -> outcome(items.addLast(new TaskRow(integer(arguments))));
                case "unshift" -> outcome(items.addFirst(new TaskRow(integer(arguments))));
                case "delete" -> outcome(items.remove(integer(arguments)));
                case "move" -> move(items, arguments);
                case "rebalance" -> affected(items.rebalance());
                case "repair" -> {
                    var parts = arguments.split(",", -1);
                    yield parts[1].isEmpty()
                            ? affected(items.repair(integer(parts[0])))
                            : affected(items.repair(integer(parts[0]), integer(parts[1])));
                }
                case "set", "set_untrusted" -> {
                    var rows = new ArrayList<TaskRow>();
                    if (!arguments.isEmpty()) {
                        for (var pair : arguments.split(",")) {
                            var parts = pair.split("=", 2);
                            rows.add(new TaskRow(integer(parts[0]), parts[1]));
                        }
                    }
                    yield affected(items.load(rows, operation.equals("set_untrusted")));
                }
                default -> throw new IllegalArgumentException(operation);
            };
            var state = state(items);
            if (!result.equals(row[4]) || !state.equals(row[5])) {
                failures.add("line " + total + ": system " + index + " scenario " + scenario + " " + operation + "("
                        + arguments + ")\n  Java: " + result + " [" + state + "]\n  JS: " + row[4] + " [" + row[5]
                        + "]");
            }
        }
        assertNoFailures(failures, total, 10);
        assertEquals(12_712, total);
    }

    private static Staquia noisy(String name, Noise noise) {
        return switch (name) {
            case "alphabet" -> Preset.ALPHABET.create(noise);
            case "default" -> Preset.DEFAULT.create(noise);
            case "ascii" -> Preset.ASCII.create(noise);
            case "base36" -> Preset.BASE36.create(noise);
            case "tiny" -> Staquia.create('!', 'a', 'z', 2, 4, 0, noise);
            default -> throw new IllegalArgumentException(name);
        };
    }

    /** {@return the position of a result, also inside a warning (it is still valid); else null} */
    private static Position usable(Result<Position, PositionError> result) {
        if (result.isOk()) {
            return result.value();
        }
        return result.error().isWarning() ? result.error().position() : null;
    }

    @Test
    @DisplayName("noise_matches_javascript: Seeded noisy lists of noise.tsv give the same positions as in JavaScript")
    void noiseMatchesJavaScript() {
        var failures = new ArrayList<String>();
        var total = 0;
        var current = "";
        var system = Staquia.defaults();
        LexicalList<Integer, TaskRow> items = LexicalList.of(system);
        Position high = null;
        for (var row : rows("noise.tsv")) {
            String name = row[0];
            String noiseName = row[1];
            String scenario = row[2];
            String seed = row[3];
            String operation = row[4];
            String arguments = row[5];
            if (!current.equals(name + "/" + noiseName + "/" + scenario)) {
                current = name + "/" + noiseName + "/" + scenario;
                Staquia.noiseSeed(Long.parseUnsignedLong(seed));
                system = noisy(name, noiseName.equals("high") ? Noise.HIGH : Noise.LOW);
                items = LexicalList.of(system);
                high = null;
            }
            String result;
            switch (operation) {
                case "push" -> result = outcome(items.addLast(new TaskRow(integer(arguments))));
                case "unshift" -> result = outcome(items.addFirst(new TaskRow(integer(arguments))));
                case "delete" -> result = outcome(items.remove(integer(arguments)));
                case "move" -> result = move(items, arguments);
                case "repair" -> result = affected(items.repair(integer(arguments.replaceAll(",+$", ""))));
                case "core" -> {
                    var ids = arguments.split(",");
                    result = encode(system.core(items.find(integer(ids[0])).orElseThrow().position(),
                            items.find(integer(ids[1])).orElseThrow().position()));
                }
                case "chain" -> {
                    var first = items.first().orElseThrow();
                    var core = system.core(first.position(), high != null ? high : first.next().position());
                    high = usable(core);
                    result = encode(core);
                }
                default -> throw new IllegalArgumentException(operation);
            }
            if (!operation.equals("chain")) {
                high = null;
            }
            total++;
            var state = state(items);
            if (!result.equals(row[6]) || !state.equals(row[7])) {
                failures.add("line " + total + ": " + name + " " + noiseName + " " + scenario + " " + operation + "("
                        + arguments + ")\n  Java: " + result + " [" + state + "]\n  JS: " + row[6] + " [" + row[7]
                        + "]");
            }
        }
        assertNoFailures(failures, total, 10);
        assertEquals(7_334, total);
    }
}
