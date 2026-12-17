package org.mifos.connector.mockpaymentschema.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.mifos.connector.mockpaymentschema.config.ThresholdProperties;
import org.mifos.connector.mockpaymentschema.schema.AuthorizationRequest;
import org.mifos.connector.mockpaymentschema.schema.AuthorizationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class BatchService {

    private final Logger logger = LoggerFactory.getLogger(BatchService.class);

    private final ThresholdProperties thresholdProperties;

    private final SendCallbackService sendCallbackService;

    private final ObjectMapper objectMapper;

    public BatchService(ThresholdProperties thresholdProperties, SendCallbackService sendCallbackService, ObjectMapper objectMapper) {
        this.thresholdProperties = thresholdProperties;
        this.sendCallbackService = sendCallbackService;
        this.objectMapper = objectMapper;
    }

    /**
     * Decides whether the batch is authorized and posts the answer to the callback URL.
     *
     * <p>
     * This runs on the async executor, so the caller already has its 202 by the time anything here happens. Whatever
     * goes wrong must therefore be logged with enough context to tie it back to a batch - before, an exception here
     * left no trace the caller could act on and no callback was ever sent.
     * </p>
     */
    @Async("asyncExecutor")
    public void getAuthorization(String batchId, String clientCorrelationId, AuthorizationRequest authRequest, String callbackUrl) {
        try {
            AuthorizationResponse response = new AuthorizationResponse();
            response.setClientCorrelationId(clientCorrelationId);
            if (authRequest.getAmount().compareTo(thresholdProperties.amount()) >= 0) {
                response.setStatus("N");
                response.setReason("Error getting authorization for the request");
            } else {
                response.setStatus("Y");
            }
            logger.info("Sending callback for batch {} to {}", batchId, callbackUrl);
            sendCallbackService.sendCallback(objectMapper.writeValueAsString(response), callbackUrl);
        } catch (Exception e) {
            logger.error("Authorization failed for batch {} with correlation id {}; no callback was sent to {}", batchId,
                    clientCorrelationId, callbackUrl, e);
        }
    }
}
