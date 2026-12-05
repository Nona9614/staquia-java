package nona.staquia;

import static nona.staquia.Systems.assertBefore;
import static nona.staquia.Systems.specSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Positions between two others: the port of the JavaScript {@code integration-tests/staquia} core specs. */
class CoreTest {

    @Test
    @DisplayName("staquia_core_between_adjacent: Should generate a position strictly between two adjacent positions")
    void betweenAdjacent() {
        var sut = specSystem();
        var start = sut.start().unwrap();
        var following = sut.next(start).unwrap();
        var core = sut.core(start, following).unwrap();
        assertBefore(start, core);
        assertBefore(core, following);
    }

    @ParameterizedTest(name = "staquia_core_narrow: Should keep the order while narrowing a gap (from left: {0})")
    @ValueSource(booleans = {false, true})
    void narrow(boolean fromLeft) {
        var sut = specSystem();
        var left = sut.start().unwrap();
        var right = sut.next(left).unwrap();
        for (var i = 0; i < 500; i++) {
            var result = sut.core(left, right);
            if (result.isErr()) {
                assertTrue(result.error() instanceof ThresholdReachedError
                        || result.error() instanceof SystemOverflowError);
                assertTrue(i > 0);
                return;
            }
            var core = result.value();
            assertBefore(left, core);
            assertBefore(core, right);
            if (fromLeft) {
                left = core;
            } else {
                right = core;
            }
        }
        fail("The gap was narrowed 500 times without reaching the threshold.");
    }

    @Test
    @DisplayName("staquia_core_argument_order: Should generate the same position regardless of the arguments order")
    void argumentOrder() {
        var sut = specSystem();
        var start = sut.start().unwrap();
        var following = sut.next(sut.next(start).unwrap()).unwrap();
        assertEquals(sut.core(start, following).unwrap().toString(), sut.core(following, start).unwrap().toString());
    }
}
