package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Helpers of the replays: the systems of the fixtures and the encoders of their results, like the JavaScript, Rust,
 * Python and C# ones.
 */
final class Replay {
    private Replay() {
    }

    /** A row of the list replays. */
    static final class TaskRow implements Positioned<Integer> {
        private final int id;
        private String position;

        TaskRow(int id) {
            this(id, "");
        }

        TaskRow(int id, String position) {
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

    /** {@return the rows of a fixture, split by tabs (the empty columns kept)} */
    static List<String[]> rows(String name) {
        var stream = Objects.requireNonNull(Replay.class.getResourceAsStream("/fixtures/" + name), name);
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines().map(line -> line.split("\t", -1)).toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** {@return the systems of {@code tests/fixtures/shared.ts}, by index, without noise} */
    static Staquia fixtureSystem(String index) {
        return switch (index) {
            case "0" -> Staquia.create('!', 'a', 'z', 5, 15, 0.15);
            case "1" -> Staquia.create('!', 'a', 'z', 4, 12, 0.15);
            case "2" -> Staquia.create('!', '°', 'ұ', 5, 15, 0.15);
            case "3" -> Staquia.create('!', 'a', 'z', 2, 3, 0.15);
            case "4" -> Staquia.create('0', '1', '9', 3, 6, 0.3);
            case "5" -> Staquia.create('!', 'a', 'c', 3, 8, 0.1);
            case "6" -> Staquia.create('!', 'a', 'z', 1, 31, 0);
            case "7" -> Preset.ASCII.create(Noise.OFF);
            case "8" -> Preset.URL_SAFE.create(Noise.OFF);
            case "9" -> Preset.BASE36.create(Noise.OFF);
            case "10" -> Staquia.fromCharacters("0bcdfghjklmnpqrstvwxyz", 3, 8, 0.1);
            default -> throw new IllegalArgumentException(index);
        };
    }

    /** {@return the position string, or the kind of error, like the JavaScript {@code encode}} */
    static String encode(Result<Position, PositionError> result) {
        if (result instanceof Result.Ok<Position, PositionError> ok) {
            return ok.value().toString();
        }
        var error = result.error();
        if (error instanceof ThresholdReachedError threshold) {
            return "!threshold:" + threshold.position();
        } else if (error instanceof CollisionRiskError risk) {
            return "!collision:" + risk.position() + ":" + risk.random();
        } else if (error instanceof SystemOverflowError) {
            return "!overflow";
        } else if (error instanceof InvalidCharacterError invalid) {
            return "!invalid:" + invalid.index();
        }
        return "!mismatch";
    }

    /** {@return the kind of a list error as JavaScript writes it} */
    static String kind(LexicalError.Kind kind) {
        return switch (kind) {
            case NOT_FOUND -> "not-found";
            case NOT_ADJACENT -> "not-adjacent";
            case POSITION -> "position";
            case INVALID_ID -> "invalid-id";
            case DUPLICATE_ID -> "duplicate-id";
            case NOT_ORDERED -> "not-ordered";
        };
    }

    static String outcome(Result<?, LexicalError> result) {
        return result.isOk() ? "ok" : "err:" + kind(result.error().kind());
    }

    /** {@return the sorted ids of the affected items, or the kind of the error} */
    static String affected(Result<List<LexicalItem<Integer, TaskRow>>, LexicalError> result) {
        if (result.isErr()) {
            return "err:" + kind(result.error().kind());
        }
        return "ok:" + result.value().stream().map(LexicalItem::id).sorted().map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    /** {@return the ids and positions of the list}; the value always holds the same position as the item. */
    static String state(LexicalList<Integer, TaskRow> items) {
        items.forEach(item -> assertEquals(item.position().toString(), item.value().getPosition()));
        return items.stream().map(item -> item.id() + "=" + item.position()).collect(Collectors.joining(","));
    }

    /** {@return a move with optional neighbors ({@code "id,after,before"}): {@code null} is no neighbor} */
    static String move(LexicalList<Integer, TaskRow> items, String arguments) {
        var parts = arguments.split(",", -1);
        var after = parts[1].isEmpty() ? null : integer(parts[1]);
        var before = parts[2].isEmpty() ? null : integer(parts[2]);
        return outcome(items.move(integer(parts[0]), after, before));
    }

    static Integer integer(String text) {
        return Integer.valueOf(text);
    }
}
