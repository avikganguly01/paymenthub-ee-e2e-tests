package org.mifos.integrationtest.common.dto.operationsapp;

import static com.google.common.truth.Truth.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * PHEE-553: since bff PHEE-530 the batch amounts are decimals with a currency, and a total can be null. The DTOs typed them
 * long/Long, so Jackson dropped the cents (26.75 read as 26) or read a null total as 0. Needs no cluster.
 */
class BatchAmountsDeserializeTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void theBatchListKeepsDecimalTotalsAndTheirCurrencies() throws Exception {
        BatchPaginatedResponse page = JSON.readValue("""
                {"totalBatches":1,"totalTransactions":4,"totalAmount":26.75,"totalApprovedCount":0,
                 "totalApprovedAmount":0,"totalSubBatchesCreated":1,
                 "totalsByCurrency":[{"currency":"USD","batches":1,"totalAmount":26.75,"totalApprovedAmount":0}],
                 "data":[{"batchId":"b1","totalAmount":26.75,"completedAmount":26.75,"failedAmount":0,
                          "ongoingAmount":0,"approvedAmount":null,"currency":"USD"}]}
                """, BatchPaginatedResponse.class);

        assertThat(page.getTotalAmount()).isEquivalentAccordingToCompareTo(new BigDecimal("26.75"));
        assertThat(page.getTotalsByCurrency().get(0).currency()).isEqualTo("USD");
        assertThat(page.getData().get(0).getCompletedAmount()).isEquivalentAccordingToCompareTo(new BigDecimal("26.75"));
        assertThat(page.getData().get(0).getApprovedAmount()).isNull();
        assertThat(page.getData().get(0).getCurrency()).isEqualTo("USD");
    }

    @Test
    void theBatchDetailKeepsADecimalBatchAmount() throws Exception {
        PaymentBatchDetail detail = JSON.readValue("{\"totalBatchAmount\":52.5,\"currency\":\"USD\"}", PaymentBatchDetail.class);

        assertThat(detail.getTotalBatchAmount()).isEquivalentAccordingToCompareTo(new BigDecimal("52.5"));
        assertThat(detail.getCurrency()).isEqualTo("USD");
    }
}
