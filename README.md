<img src="https://nona9614.github.io/staquia/brand/staquia.svg" alt="" width="72" align="right" />

# Staquia for Java

[![Maven Central](https://img.shields.io/maven-central/v/io.github.nona9614/staquia.svg)](https://central.sonatype.com/artifact/io.github.nona9614/staquia)
[![CI](https://github.com/Nona9614/staquia-java/actions/workflows/ci.yml/badge.svg)](https://github.com/Nona9614/staquia-java/actions/workflows/ci.yml)
[![API](https://img.shields.io/badge/API-javadoc-blue.svg)](https://nona9614.github.io/staquia-java/)
![Java](https://img.shields.io/badge/Java-17%2B-blue.svg)
![dependencies](https://img.shields.io/badge/dependencies-0-brightgreen.svg)
[![license](https://img.shields.io/badge/license-MIT-blue.svg)](#license)

Short lexicographic positions for ordered lists: moving an item writes one row.

- Zero dependencies, Java 17 or later (Spring Boot 3+, Jakarta EE 10, Android with desugaring), a module (`nona.staquia`) and javadoc for every public type.
- Nothing throws for a failed operation: every one returns a `Result` you check, with the error as a record you can match.
- The same positions in all seven languages, checked with more than 50,000 recorded operations.

Staquia is a configurable, zero dependency, lexicographic **position** algorithm. It solves the reinsertion and sorting problem of long lists: every item stores a short string position, and sorting those strings gives the order of the list.

When an item is moved, only **its own** position changes, the surrounding items never need to be updated. This makes it ideal for lists and tables stored in a database, where reordering one row should mean writing one row: no more `@OrderColumn` rewriting every row of the list.

To have a full detailed explanation you can go to the [documentation site](https://nona9614.github.io/staquia/#view=get-started&lang=java) (how positions work, using them in a database, error handling), and every type and method is in the [API reference](https://nona9614.github.io/staquia-java/).

<!-- stq:begin libraries -->
This library is the Java version of Staquia, which exists in seven languages. For the same system and operations all of them create **the same positions**, so a Spring server can read and write the positions stored by a JavaScript app. The tests of the repository replay more than 50,000 operations recorded with the JavaScript library and assert the same strings.

| Language | Package | Latest version |
| -------- | ------- | -------------- |
| JavaScript | [staquia on npm](https://www.npmjs.com/package/staquia) | [![latest JavaScript version](https://img.shields.io/npm/v/staquia?label=npm)](https://www.npmjs.com/package/staquia) |
| Rust | [staquia on crates.io](https://crates.io/crates/staquia) | [![latest Rust version](https://img.shields.io/crates/v/staquia?label=crates.io)](https://crates.io/crates/staquia) |
| Python | [staquia on PyPI](https://pypi.org/project/staquia/) | [![latest Python version](https://img.shields.io/pypi/v/staquia?label=PyPI)](https://pypi.org/project/staquia/) |
| C# | [Staquia on NuGet](https://www.nuget.org/packages/Staquia) | [![latest C# version](https://img.shields.io/nuget/v/Staquia?label=NuGet)](https://www.nuget.org/packages/Staquia) |
| Java (this one) | [io.github.nona9614:staquia on Maven Central](https://central.sonatype.com/artifact/io.github.nona9614/staquia) | [![latest Java version](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Frepo1.maven.org%2Fmaven2%2Fio%2Fgithub%2Fnona9614%2Fstaquia%2Fmaven-metadata.xml&label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.nona9614/staquia) |
| Swift | [staquia-swift (Swift Package Manager)](https://github.com/Nona9614/staquia-swift) | [![latest Swift version](https://img.shields.io/github/v/tag/Nona9614/staquia-swift?sort=semver&label=tag)](https://github.com/Nona9614/staquia-swift) |
| Go | [github.com/Nona9614/staquia-go](https://pkg.go.dev/github.com/Nona9614/staquia-go) | [![latest Go version](https://img.shields.io/github/v/tag/Nona9614/staquia-go?sort=semver&label=tag)](https://pkg.go.dev/github.com/Nona9614/staquia-go) |
<!-- stq:end libraries -->

- [Install](#install)
- [Quick start](#quick-start)
- [How positions work](#how-positions-work)
- [Creating a system](#creating-a-system) (and [presets](#presets))
- [Positions](#positions)
- [Results and errors](#results-and-errors)
- [Lexical list](#lexical-list)
- [Storing positions in a database](#storing-positions-in-a-database)
- [Concurrent edits (noise)](#concurrent-edits-noise)
- [Differences with JavaScript](#differences-with-javascript)

## Install

Maven:

```xml
<dependency>
  <groupId>io.github.nona9614</groupId>
  <artifactId>staquia</artifactId>
  <version>0.2.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.nona9614:staquia:0.2.0")
```

The package is `nona.staquia` (`import nona.staquia.Staquia;`), and the module `nona.staquia`.

## Quick start

Any class with an id and a position string works: implement `Positioned<I>` (its `getId()`, `getPosition()` and `setPosition(String)` are the JavaBeans names, so a JPA entity fits as it is), or pass the functions that read them (see [Lexical list](#lexical-list)).

```java
import java.util.List;
import nona.staquia.*;

public class QuickStart {
    public static final class TaskRow implements Positioned<Integer> {
        private final int id;
        private final String title;
        private String position = "";

        public TaskRow(int id, String title) {
            this.id = id;
            this.title = title;
        }

        public Integer getId() { return id; }
        public String getTitle() { return title; }
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
    }

    public static void main(String[] args) {
        LexicalList<Integer, TaskRow> tasks = LexicalList.of(Staquia.alphabet());

        // Every operation returns a Result: an Ok with the value, or an Err with what failed
        for (var row : List.of(new TaskRow(1, "Write"), new TaskRow(2, "Review"), new TaskRow(3, "Publish"))) {
            var added = tasks.addLast(row);
            if (added.isErr()) System.out.println(added.error().message()); // for example a repeated id
        }

        // Moves "Publish" between "Write" and "Review": only its position changes, save this one row
        var moved = tasks.move(3, 1, 2);
        if (moved.isOk())
            System.out.println(moved.value().value().getTitle() + " is the only row to save");
        else
            System.out.println(moved.error().message()); // for example a gap with no room left

        // The list in order: Write, Publish, Review
        tasks.forEach(item -> System.out.println(item.value().getPosition() + " " + item.value().getTitle()));
    }
}
```

Run it with `java QuickStart.java` (the jar on the class path). It prints `Publish is the only row to save`, then the three rows in their new order. Every new position ends with one random digit, the low noise of the presets (see [Concurrent edits](#concurrent-edits-noise)): `"mmmmm"`, `"mmmmn"` and `"mmmmo"` with a random letter each, and the moved task a position between the first two.

## How positions work

A system has a zero character and a range of characters from `first` to `last`: they are the digits of a number system of base `(last - first) + 2`. A position is a number written with those digits, split in two sections:

- `N`, of a fixed length `ln`: stacking an item before or after the list adds or subtracts `1` here, so positions never get longer.
- `Z`, of up to `lz` digits: moving an item between two adjacent positions takes the middle value here, one digit longer.

Positions compare exactly as their strings, so a database sorts them with a plain `ORDER BY position`. Moving items again and again into the same gap makes positions grow: the system warns at the **threshold** length and fails at the **overflow** length, and the list can then be repaired around that item (`repair`, only the positions near it spaced again) or rebalanced (every position spaced again).

## Creating a system

```java
// The alphabet: '!' is 0, 'a' is 1 and 'z' is 26, a base 27 system
var alphabet = Staquia.create('!', 'a', 'z', 5, 15, 0.15);
var info = alphabet.info();
System.out.println(info.base() + " " + info.maxLength() + " " + info.thresholdLength()); // 27 20 17
```

`create` checks the configuration once and throws a `CreateException` (an `IllegalArgumentException`) when it breaks a rule, the same rules and messages as the other libraries:

- the characters are not `zero < first <= last`, or one is a surrogate (the range can't include `U+D800` to `U+DFFF`), so Java, JavaScript, Rust, Python, C#, UTF-8 and UTF-16 compare them in the same order,
- `ln` or `lz` is below `1`, or `ln + lz` is above `32` (`Staquia.LENGTH_LIMIT`),
- the threshold factor is not from `0` to `1`,
- the noise doesn't leave 2 digits of `lz` for the order.

A configuration written by hand can only fail by a bug, so `create` is enough. For one that comes from your settings or your users, `tryCreate` returns the `CreateError` instead:

```java
var created = Staquia.tryCreate('!', 'a', 'z', settings.ln(), settings.lz(), 0.15, Noise.OFF);
if (created.isOk()) useSystem(created.value());
else System.out.println(created.error().message()); // "The lengths must be ln >= 1, lz >= 1 and ln + lz <= 32 (got ln = 0, lz = 15)."
```

### Presets

Ready to use systems, no parameters to choose. `Staquia.ascii()` and the other shortcuts have the defaults; `Preset.URL_SAFE.create(6, 20, 0.15, Noise.HIGH)` changes them (an invalid change throws a `CreateException`).

| Preset | Characters | Base | Start | Pick it when |
| --- | --- | --- | --- | --- |
| `Staquia.ascii()` | `!` + printable ASCII from `#` to `~` without `'`, `\` and `` ` `` | 90 | `PPPPP!` | you want plain ASCII: the most compact per byte, nothing to escape in JSON, SQL or logs |
| `Staquia.urlSafe()` | `-`, `0`-`9`, `A`-`Z`, `_`, `a`-`z` | 64 | `VVVVV-` | positions go in URLs, file names or HTML ids |
| `Staquia.base36()` | `0`-`9`, `a`-`z` | 36 | `iiiii0` | the column is case insensitive (SQL Server's and MySQL's defaults, spreadsheets) or keys must be alphanumeric |
| `Staquia.alphabet()` | `!` + `a`-`z` | 27 | `mmmmm!` | you want to read them in logs and docs (every example here uses it) |
| `Staquia.defaults()` | `!` + `°` to `ұ` | 1027 | `ʰʰʰʰʰ!` | the shortest in characters (PostgreSQL `varchar(n)` counts characters) |

Every preset has `ln = 5`, `lz = 20` (positions up to 25 characters, a `varchar(25)` column), a threshold of `0.15` and low noise. The start positions of the table are without the noise.

Any other set of characters works too, not only a range: `Staquia.fromCharacters(characters, ln, lz, threshold)` takes the zero followed by every digit, sorted by their code.

```java
// The digits without the vowels: '0' is the zero, base 22
var noVowels = Staquia.fromCharacters("0bcdfghjklmnpqrstvwxyz", 5, 15, 0.15);
```

A system is immutable and safe to share between threads: create one when your app starts and reuse it (a Spring `@Bean`, for example).

## Positions

```java
var system = Staquia.create('!', 'a', 'z', 5, 15, 0.15);

// Every function returns a Result: unwrap only what can't fail, handle the rest
var start = system.start().expect("a new system has room to start");   // the middle digit, as much room before as after
var after = system.next(start).expect("the start has a next value");
var core = system.core(start, after);                                   // between both, in either order
System.out.println(core.isOk() ? start + " " + core.value() + " " + after : core.error().message()); // mmmmm! mmmmmn mmmmn!

// From a stored string; shorter strings are completed with zeroes to the right
var forged = system.forge("xy");
System.out.println(forged.isOk() ? forged.value().toString() : forged.error().message()); // xy!!!!
```

A `Position` is an immutable value: its digits and the meaning of them (the characters of its system and `ln`), with no reference to the system, so it can be compared (`compareTo`, `isBefore`, `isAfter`, `equals`), hashed and shared freely. `toString()` is the value to store and `length()` its length. A position never equals a string (`position.equals("mmmmm")` is just `false`): compare `position.toString().equals("mmmmm")`. `position.n()`, `position.z()` and `position.digits()` give its digits, and `system.fromDigits(digits)` creates a position back from them.

## Results and errors

Every operation that can fail returns a `Result<T, E>`, a sealed interface: an `Ok` with its `value()`, or an `Err` with its `error()`. Check it with `isOk()`, a pattern or `match`, and handle the error: it tells what failed and how to fix it.

The errors are records that implement the sealed `StaquiaError`, so `instanceof` patterns (Java 17) or a `switch` with record patterns (Java 21) match the ones you handle:

```java
var result = system.forge("abC");
String message;
if (result.isOk()) message = "valid " + result.value();
else if (result.error() instanceof InvalidCharacterError invalid) message = "not a digit at " + invalid.index();
else message = result.error().message();
System.out.println(message); // not a digit at 2

// A threshold warning still has a valid position: use it, and repair the list soon
var stored = system.forge("m".repeat(17));
var position = stored.isOk() ? stored.value()
        : stored.error() instanceof ThresholdReachedError warning ? warning.position() : null;
```

| Error | When |
| --- | --- |
| `InvalidCharacterError` | `forge` found a character that is not a digit of the system (`index()`, `character()`) |
| `SystemOverflowError` | the position would be longer than `ln + lz` (`length()`, `limit()`), or `next` of the last value of `N` / `previous` of the first one (`direction()`) |
| `ThresholdReachedError` | the position reached the threshold: it is still valid (`position()`) but the list should be repaired |
| `CollisionRiskError` | the random digits of the noise didn't fit whole: the position is valid (`position()`) but more likely to collide |
| `SystemMismatchError` | the position was created by a system with another configuration |
| `LexicalError` | an operation of a list failed: its `kind()` tells why, `id()` is the item and `cause()` the position error behind it |
| `CreateError` | the configuration of a system breaks a rule (`kind()`), in `tryCreate` and inside a `CreateException` |

`PositionError` is the sealed parent of the position errors, and its `isWarning()` tells the two that still carry a valid position. When a failure can only be a bug in your code, `expect("why it can't fail")` returns the value or throws a `StaquiaException` with your message and the error. `unwrap()` throws without saying why: keep it as a last resort, for scripts and tests.

The helpers follow `Optional`, and each runs on its own case and passes the other one along, so they need no check first:

| Helper | On an `Ok` | On an `Err` | Rust's name |
| --- | --- | --- | --- |
| `map(fn)` | changes the value | passes the error along | `map` |
| `mapErr(fn)` | passes the value along | changes the error, like into one of your app | `map_err` |
| `flatMap(fn)` | calls the next operation that can fail | passes the error along, `fn` is not called | `and_then` |
| `or(fn)` | passes the value along | recovers with an operation that can fail | `or_else` |
| `orElse(other)`, `orElseGet(fn)` | the value | the fallback, without throwing | `unwrap_or`, `unwrap_or_else` |
| `isOkAnd(fn)`, `isErrAnd(fn)` | `fn(value)`, `false` | `false`, `fn(error)` | `is_ok_and`, `is_err_and` |
| `peek(fn)`, `peekErr(fn)` | calls `fn` with the value | calls `fn` with the error | `inspect`, `inspect_err` |

```java
var second = system.start().flatMap(system::next); // stops at the first error
System.out.println(second.map(Position::toString).orElse("none")); // mmmmn!

var last = system.forge("zzzzz").unwrap();
System.out.println(system.next(last).isErrAnd(SystemOverflowError.class::isInstance)); // true
```

## Lexical list

`LexicalList<I, T>` keeps the order of your values and their positions in sync, as a doubly linked list of items found by their id. Every operation writes the new position into the changed values and returns them: in the usual case only one, the only row to save. When an operation fails, neither the list nor your values change.

| Method | |
| --- | --- |
| `addLast(value)` / `addFirst(value)` | adds at the end / start |
| `move(id, after, before)` | moves between two neighbors (`null` is no neighbor), only the moved item changes |
| `moveAfter(id, after)` / `moveBefore(id, before)` | moves to the end, after the last item / to the start, before the first one |
| `remove(id)` | removes the item and gives its value back |
| `load(values)` | loads rows already sorted by position (any `Iterable`), verified and not changed |
| `loadUntrusted(values)` (or `load(values, true)`) | loads untrusted rows and repairs them: sorted, duplicates and invalid positions given new ones |
| `sort(comparator)` | sorts (stable) and spaces every position again from the start |
| `rebalance()` | spaces every position again keeping the order |
| `repair(id)` / `repair(id, reach)` | spaces again only the positions around an item (8 on each side), to retry after its gap is full |
| `head()` / `tail()` | the position a new item would get at the start / end |
| `size()`, `for`, `stream()`, `reversed()`, `get(i)`, `find(id)`, `contains(id)`, `first()`, `last()` | reading |
| `select(id)` / `deselect()` / `selected()` | the selected item, cleared when it is removed |

Each `LexicalItem` has the `id()`, your `value()`, its `position()` and its `previous()` and `next()` items. For a class you can't change (a record, a class of another library), pass the functions that read the id and the position and write it:

```java
record Card(long id, String position) {}

var cards = new HashMap<Long, String>();
var list = new LexicalList<Long, Card>(
        Staquia.ascii(),
        Card::id,
        Card::position,
        (card, position) -> cards.put(card.id(), position));
```

When a move fails because its gap is full, repair the positions around it and move again:

```java
var result = list.move(id, after, before);
if (result.isErr() && result.error().kind() == LexicalError.Kind.POSITION) {
    var repaired = list.repair(after);
    if (repaired.isOk()) {
        saveAll(repaired.value()); // usually 17 rows or fewer, in one transaction
        result = list.move(id, after, before);
    }
}
```

`repair` takes any item next to the full gap: the item before it, or the one after it when the move goes to the top and there is no item before it (`list.repair(after != null ? after : before)`).

## Storing positions in a database

<!-- stq:begin database -->
Store the position in a text column and always read the rows `ORDER BY position`. The database **must compare the positions byte by byte** (a binary collation), otherwise its order won't match the library order: many collations ignore symbols like the `!` zero, or the letter case.

| Database   | Binary collation                                            |
| ---------- | ----------------------------------------------------------- |
| PostgreSQL | `COLLATE "C"` or `COLLATE "POSIX"`                          |
| MySQL      | `utf8mb4_bin`                                               |
| SQL Server | `Latin1_General_100_BIN2_UTF8` (or any `_BIN2` collation)   |
| SQLite     | `BINARY` (the default)                                      |
| MongoDB    | The default string comparison, without a `collation` option |

```sql
-- PostgreSQL
CREATE TABLE tasks (
  id       serial PRIMARY KEY,
  list_id  integer NOT NULL,
  title    text NOT NULL,
  position varchar(25) COLLATE "C" NOT NULL,
  -- One position per list, checked at the end of the transaction
  CONSTRAINT tasks_position UNIQUE (list_id, position) DEFERRABLE INITIALLY DEFERRED
);
```

`varchar(25)` holds every position of the presets. Check the collation once when you create the table: `SELECT collation_name FROM information_schema.columns WHERE table_name = 'tasks' AND column_name = 'position'` must name a binary collation (empty means the database default, which is rarely binary). A wrong collation fails late, at the first position with a `!`: loading the rows returns a `LexicalError.Kind.NOT_ORDERED` error that shows both positions. `load(rows, true)` would hide it and rewrite positions on every load, so fix the collation instead.

Only PostgreSQL can defer the unique check to the end of the transaction. SQLite (drop `COLLATE` and `DEFERRABLE`, keep a plain `UNIQUE (list_id, position)`), MySQL and SQL Server check it row by row or statement by statement, so a `repair` or `rebalance` saved row by row can fail: a new position may still belong to a row saved a moment later. Save those rows in two steps in the same transaction: first `UPDATE tasks SET position = CONCAT(' ', id) WHERE id IN (...)` (on SQLite write `' ' || id`: `CONCAT` only exists since SQLite 3.44), then the new positions.

Two users who move items into the same gap at the same time can get the same position (noise makes it rare). The unique constraint rejects the second write: roll back, read the rows again and repeat the move with the new neighbors.

Read the rows `ORDER BY position` into a list with `load(rows)` (a Spring Data `findByListIdOrderByPositionAsc` gives them), and save only the rows each operation returns. A new row has no id until the `INSERT`, so take its position first, `list.tail()` for the end or `list.head()` for the top, and let the database give the id: `INSERT INTO tasks (list_id, title, position) VALUES (...) RETURNING id`. The [Database chapter](https://nona9614.github.io/staquia/#view=database&lang=java) has the tables for SQLite, MySQL and SQL Server, the ORM recipes and how to migrate an integer order column.
<!-- stq:end database -->

With JPA, the entity implements `Positioned` as it is, and the column replaces an `@OrderColumn` that rewrites every row of the list:

```java
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"list_id", "position"}))
public class TaskEntity implements Positioned<Long> {
    @Id @GeneratedValue private Long id;
    @Column(name = "list_id") private long listId;
    @Column(length = 25, nullable = false) private String position; // COLLATE "C" in the migration (PostgreSQL)

    public Long getId() { return id; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
}
```

JPA's `@UniqueConstraint` can't be deferred: on PostgreSQL leave it out and add the `DEFERRABLE` constraint above in the migration (Flyway or Liquibase).

## Concurrent edits (noise)

When two clients move an item into the same gap at the same time, both get the **same** position and the unique constraint of the database rejects one of the writes. With noise every new position ends with random digits, so both writes succeed. The default system and the presets have **low** noise; `create` and `fromCharacters` have none unless you pass it:

```java
var noisy = Staquia.defaults(Noise.HIGH); // or Staquia.alphabet(Noise.OFF), Preset.ASCII.create(Noise.HIGH)...
System.out.println(noisy.start().unwrap().length()); // 7: N and two random digits
```

| Noise | Random digits | Collision odds of two clients (default system) | Moves into one gap (default system) |
| --- | --- | --- | --- |
| `Noise.OFF` (`create`) | 0 | always the same position | 160 to 176 |
| `Noise.LOW` (presets) | 1 | 1 in 1,026 | about 100 to 158 |
| `Noise.HIGH` | 2 | 1 in about a million | about 98 to 150 |

- The two items keep an arbitrary but **stable** order: the strings never change, so every client and every `ORDER BY` sees the same one.
- Positions still sort as **plain strings**: the random digits never make a position pass its neighbor, and a position never ends with the zero.
- When the random digits don't fit whole a `CollisionRiskError` is returned with the valid position: `repair` the list.
- Only `start`, `next`, `previous` and `core` (and so `addLast`, `addFirst` and `move`) are noisy. `rebalance`, `sort`, `load` and `repair` stay deterministic.
- `system.deterministic()` returns the same system without the random digits, `noisy()` with them again.

The random digits come from **SplitMix64**, the same generator as the other libraries, with one state per thread seeded from the operating system (`SecureRandom`), so you never need to seed it. `Staquia.noiseSeed(42)` seeds the current thread and gives the same digits on every run and the same positions as the other languages, for tests. Never give every client the same seed (a constant or the clock), or they all draw the same digits and collide again.

## Interfaces

Like the JavaScript library, the API is split in interfaces, so your code can depend on what it uses and swap the implementation (a fake or a decorator in your tests):

- `Staquia` implements `Forger` (`start`, `next`, `previous`, `core`, `forge`, `fromDigits`), `Spacer` (`spread`, `stackRoom`), `OverflowVerifier` (`hasOverflow`, `isThresholdReached`) and `ConfigurableNoise<Staquia>` (`deterministic`, `noisy`, `isDeterministic`).
- `LexicalList<I, T>` implements `ListReader` (finding, selecting and reading in order), `ListEditor` (adding, moving and removing) and `ListSpacer` (`load`, `sort`, `rebalance`, `repair`).

```java
// Depends on Forger only: the system in production, anything that implements it in a test
public final class Ordering {
    private final Forger forger;

    public Ordering(Forger forger) { this.forger = forger; }

    public Optional<String> between(Position before, Position after) {
        return forger.core(before, after).toOptional().map(Position::toString);
    }
}
```

## Differences with JavaScript

The logic and the positions are the same; the API follows Java conventions:

- camelCase and the names of `Deque`: `addLast` / `addFirst` instead of `push` / `unshift`, `remove(id)` instead of `delete`, `find(id)` returns an `Optional`, `get(i)` instead of `at`, `stream()` and `for` instead of `toArray()`, `select(id)` / `deselect()`.
- `move(id, after, before)` takes `null` for a missing neighbor, and `moveAfter(id, after)` / `moveBefore(id, before)` move to an end.
- `LexicalItem.previous()` and `next()` are the neighbor items instead of their ids.
- `load(rows)` and `loadUntrusted(rows)` (or `load(rows, true)`) instead of `set` and `setUntrusted`; `sort(comparator)` is stable; `load`, `sort`, `rebalance` and `repair` return the affected items.
- `create` and `fromCharacters` throw a `CreateException` (an `IllegalArgumentException`) for an invalid configuration, like any invalid argument in Java; `tryCreate` and `tryFromCharacters` return the `CreateError` instead. The presets with other lengths are `Preset.ASCII.create(ln, lz, threshold, noise)`.
- A system is immutable: `deterministic()` and `noisy()` return a system instead of switching the same one. Its configuration is a record, `system.info()`.
- The errors are records: `OverflowError` is `SystemOverflowError`, and `LexicalError.kind()` is an enum (`LexicalError.Kind.NOT_FOUND`).
- `Result` is a sealed interface with `Ok` and `Err` records, `match`, `toOptional`, `expect`, `unwrap` and helpers named like `Optional`: `flatMap` is JavaScript's `andThen`, `or` its `orElse`, `orElse(other)` its `unwrapOr` and `peek` its `inspect`.
- `Staquia.noiseSeed(long)` reads the 64 bits as unsigned: pass `Long.parseUnsignedLong("…")` for a seed above `Long.MAX_VALUE`.
- `position.length()` is the length of the stored string (`"mmmmm!"` is 6); JavaScript's `position.length` is the length measured when the position was created, which doesn't count the zeroes that complete it (5). The checks use that measured length in every language.

## Running the tests

```bash
mvn test
```

The tests of the JavaScript library are ported with the same names (`src/test/java/nona/staquia`), and every example of this README is compiled and run by `ReadmeTest`.

`CrossLanguageTest` replays the operations recorded in `src/test/resources/fixtures/*.tsv` with the JavaScript library: 33,229 positions, 12,712 list operations and 7,334 seeded noisy operations, all identical. To record them again, from the `javascript/` folder of the staquia repository:

```bash
node_modules/.bin/tsx ../rust/tests/fixtures/generate.ts
```

and copy `rust/tests/fixtures/*.tsv` to `java/src/test/resources/fixtures/`.

## License

[MIT](LICENCE)
