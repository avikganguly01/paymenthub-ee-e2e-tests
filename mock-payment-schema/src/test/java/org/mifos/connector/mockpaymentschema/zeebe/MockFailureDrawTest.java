package org.mifos.connector.mockpaymentschema.zeebe;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.mifos.connector.mockpaymentschema.config.MockFailureProperties;

/** PHEE-436: failure injection was inexact (100 % still succeeded 1 % of the time) and couldn't be repeated. */
class MockFailureDrawTest {

    private static ZeebeeWorkers workers(int percentage, Long seed) {
        return new ZeebeeWorkers(null, null, null, new MockFailureProperties(percentage, seed));
    }

    @Test
    void zeroNeverFails_andAHundredAlwaysFails() {
        assertThat(IntStream.range(0, 100).noneMatch(draw -> ZeebeeWorkers.fails(draw, 0))).isTrue();
        assertThat(IntStream.range(0, 100).allMatch(draw -> ZeebeeWorkers.fails(draw, 100))).isTrue();
    }

    @Test
    void aPercentageFailsThatManyDrawsOutOfAHundred() {
        assertThat(IntStream.range(0, 100).filter(draw -> ZeebeeWorkers.fails(draw, 30)).count()).isEqualTo(30);
    }

    @Test
    void aSeedRepeatsTheSequence() {
        assertThat(outcomes(workers(50, 42L))).isEqualTo(outcomes(workers(50, 42L))).contains(true, false);
    }

    private static List<Object> outcomes(ZeebeeWorkers workers) {
        List<Object> outcomes = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            outcomes.add(workers.setSuccessOrFailure(MockScenario.BLOCK, new HashMap<>()).get(MockScenario.BLOCK.failureVariable()));
        }
        return outcomes;
    }
}
