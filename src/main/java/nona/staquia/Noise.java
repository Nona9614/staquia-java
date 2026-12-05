package nona.staquia;

/**
 * How many random digits end every new position, so two clients moving an item into the same gap at the same time
 * rarely get the same position: {@link #OFF} 0, {@link #LOW} 1 and {@link #HIGH} 2.
 *
 * <p>The digits are taken from {@code lz}, which must leave at least 2 for the order. The presets have {@link #LOW};
 * {@link Staquia#create} and {@link Staquia#fromCharacters} have {@link #OFF} unless it is passed.</p>
 */
public enum Noise {
    /** No random digits: the same positions every time. */
    OFF,

    /** One random digit (1 in 1,026 for two clients on the default system). */
    LOW,

    /** Two random digits (1 in about a million for two clients on the default system). */
    HIGH,
}
