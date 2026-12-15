package org.mifos.integrationtest.common.dto.operationsapp;

import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BatchPaginatedResponse {

    long totalBatches;
    long totalTransactions;
    BigDecimal totalAmount;
    long totalApprovedCount;
    BigDecimal totalApprovedAmount;
    long totalSubBatchesCreated;
    // per currency, as the bff gives them since PHEE-530 (PHEE-553)
    List<CurrencyTotal> totalsByCurrency;
    List<Batch> data;
}
