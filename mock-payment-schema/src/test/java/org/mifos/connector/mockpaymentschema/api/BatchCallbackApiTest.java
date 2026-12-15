package org.mifos.connector.mockpaymentschema.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** PHEE-545: the batch callback URL Gazelle sets answered 404. */
class BatchCallbackApiTest {

    private final BatchCallbackApi api = new BatchCallbackApi();

    @Test
    void aCallbackIsAcceptedAndCanBeReadBack() {
        assertThat(api.last("b1").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(api.receive("b1", "{\"batchId\":\"b1\",\"message\":\"done\"}").getStatusCode()).isEqualTo(HttpStatus.OK);

        assertThat(api.last("b1").getBody()).isEqualTo("{\"batchId\":\"b1\",\"message\":\"done\"}");
    }

    @Test
    void onlyTheNewestBatchesAreKept() {
        for (int i = 0; i <= BatchCallbackApi.KEPT; i++) {
            api.receive("b" + i, "x");
        }
        assertThat(api.last("b0").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(api.last("b" + BatchCallbackApi.KEPT).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
