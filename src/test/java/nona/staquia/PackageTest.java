package nona.staquia;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The package itself: the limits shared with the other languages. */
class PackageTest {

    @Test
    @DisplayName("max_length_is_the_same_as_the_other_languages")
    void maxLengthIsTheSameAsTheOtherLanguages() {
        assertEquals(32, Staquia.LENGTH_LIMIT);
    }

    @Test
    @DisplayName("module_exports_only_the_api: The internals are package-private")
    void moduleExportsOnlyTheApi() {
        assertEquals("nona.staquia", Staquia.class.getPackageName());
        assertEquals(false, java.lang.reflect.Modifier.isPublic(Forging.class.getModifiers()));
        assertEquals(false, java.lang.reflect.Modifier.isPublic(FixedDigits.class.getModifiers()));
    }
}
