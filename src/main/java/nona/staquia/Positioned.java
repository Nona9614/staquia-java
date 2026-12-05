package nona.staquia;

/**
 * An object a {@link LexicalList} can store: it has an id and a position string, the column to save. The getters and
 * the setter follow the JavaBeans names, so a JPA entity with {@code getId()}, {@code getPosition()} and
 * {@code setPosition(String)} implements it as it is. To store a class you can't change (a record, a class of another
 * library), pass functions to the {@link LexicalList} constructor instead.
 *
 * @param <I> the type of the id
 */
public interface Positioned<I> {

    /** {@return the id of the object, unique in the list} */
    I getId();

    /** {@return the position string: the list reads it when it loads the rows} */
    String getPosition();

    /**
     * Writes a new position string: the list calls it on every change.
     *
     * @param position the new position
     */
    void setPosition(String position);
}
