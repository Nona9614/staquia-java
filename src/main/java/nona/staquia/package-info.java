/**
 * Short lexicographic positions for ordered lists: every item stores a short string, and sorting those strings gives
 * the order of the list. Moving an item changes only its own position, so reordering one row writes one row.
 *
 * <p>Pick a system ({@link nona.staquia.Staquia#alphabet()}, {@link nona.staquia.Staquia#ascii()}...) and create
 * positions with it, or keep a list and its positions in sync with {@link nona.staquia.LexicalList}. Nothing throws for
 * a failed operation: every one returns a {@link nona.staquia.Result} with the position or the error that explains
 * it. The positions are the same as the ones of the JavaScript, Rust, Python and C# libraries.</p>
 */
package nona.staquia;
