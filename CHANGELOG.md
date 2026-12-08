# Staquia (Java) Changelog

Select a version below to view the changelog history:

- [Staquia 0.3.0](#v030) **Current**
- [Staquia 0.2.0](#v020)
- [Staquia 0.1.0](#v010)

## V0.3.0

The same positions as 0.2.0, the JavaScript library 0.10.0, the Rust crate 0.6.0, the Python package 0.2.0, the C# library 0.4.0, the Swift package 0.2.0 and the Go module 0.1.0.

- `Result` gets helpers named like `Optional`: `map`, `mapErr`, `flatMap` (Rust's `and_then`), `or` (`or_else`), `orElse(other)` (`unwrap_or`), `orElseGet` (`unwrap_or_else`), `isOkAnd`, `isErrAnd`, `peek` (`inspect`) and `peekErr` (`inspect_err`). The same helpers as the JavaScript library 0.10.0 and the C# library 0.4.0, with Java's names: in Java `orElse` is the fallback value and `Function.andThen` composes functions.

## V0.2.0

The same positions as 0.1.0, the JavaScript library 0.8.0, the Rust crate 0.5.0, the Python package 0.1.1, the C# library 0.2.0, the Swift package 0.2.0 and the Go module 0.1.0.

- `Staquia.defaults(Noise)`, `ascii(Noise)`, `urlSafe(Noise)` and `base36(Noise)`, like `alphabet(Noise)`.
- `list.loadUntrusted(values)`, the same as `load(values, true)`. The javadoc of `move` says either neighbor may be `null`.
- README: the quick start is one class with `main` that runs as pasted and prints the list; the shared database section and package table.
- The not-ordered error of `load` names the two positions as they were received, and tells first to check that the database compares positions byte by byte (Postgres: `COLLATE "C"`): rows read with `ORDER BY position` come out of order with a wrong collation, and `load(values, true)` would hide that. Before, it only suggested loading untrusted.
- README: the retry when two users move into the same gap (roll back, read again, move again); a position never equals a string, compare `toString()`; the ASCII preset row no longer lists `"`, which is below `#` anyway.

## V0.1.0

The first version: the same positions as the JavaScript library 0.8.0, the Rust crate 0.4.0, the Python package 0.1.1 and the C# library 0.2.0.

- **Package:** `io.github.nona9614:staquia` on Maven Central, the `nona.staquia` package and module, Java 17 or later, zero dependencies, with sources and javadoc jars signed with the key `EFB669BC98E42193`.
- **Systems:** `Staquia.create(zero, first, last, ln, lz, threshold[, noise])`, `Staquia.fromCharacters(...)` and the presets `Staquia.defaults()`, `alphabet()`, `ascii()`, `urlSafe()` and `base36()` (`ln = 5`, `lz = 20`, threshold `0.15`, low noise); `Preset.ASCII.create(ln, lz, threshold, noise)` changes them. An invalid configuration throws a `CreateException` (an `IllegalArgumentException`); `tryCreate` and `tryFromCharacters` return the `CreateError` instead. `system.info()` is the configuration as a record.
- **Positions:** `start`, `next`, `previous`, `core`, `forge`, `fromDigits`, `spread` and `stackRoom`, returning a `Result`. `Position` is an immutable value that compares (`compareTo`, `isBefore`, `isAfter`) and hashes like its string.
- **Results and errors:** `Result<T, E>` is a sealed interface with `Ok` and `Err` records, `match`, `toOptional`, `expect` and `unwrap`. The errors are records of the sealed `StaquiaError`: `InvalidCharacterError`, `SystemOverflowError` (JavaScript's `OverflowError`, with the edges of `N` as a `direction`), `ThresholdReachedError`, `CollisionRiskError`, `SystemMismatchError`, `LexicalError` (with `kind`, `id` and the position error as `cause`) and `CreateError`.
- **Noise:** `Noise.OFF`, `LOW` and `HIGH`, SplitMix64 with one state per thread seeded from `SecureRandom`, and `Staquia.noiseSeed(long)` for tests.
- **LexicalList:** `addLast`, `addFirst`, `remove`, `move(id, after, before)` (`null` for no neighbor), `moveAfter`, `moveBefore`, `load(rows[, untrusted])`, `sort(comparator)`, `rebalance` and `repair(id[, reach])`, for any `Positioned` value (a JPA entity as it is) or any value with functions; it reads in order with `for`, `stream()`, `reversed()`, `get(i)` and `find(id)`.
- **Interfaces:** `Staquia` implements `Forger`, `Spacer`, `OverflowVerifier` and `ConfigurableNoise`; `LexicalList` implements `ListReader`, `ListEditor` and `ListSpacer`.
- **Tests:** the JavaScript specs ported with the same names (JUnit 5), the cross-language fixtures (33,229 positions, 12,712 list operations, 7,334 seeded noisy operations) replayed identically, and every README example compiled and run. CI on Java 17, 21 and 25, with the javadoc lint.
