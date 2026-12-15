package org.mifos.connector.mockpaymentschema.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Receives bulk-processor's batch callback, as the client institution would. Gazelle's batch scripts set the batch's
 * X-CallbackURL to this service's {@code /batches/{batchId}/callback}, which didn't exist: every batch's callback got
 * 404, and the workflow retried it and recorded a callback failure (PHEE-545). The last callback of each batch
 * is kept (the newest 1000 batches) so a test can read it back.
 */
@RestController
public class BatchCallbackApi {

    static final int KEPT = 1000;

    private static final Logger logger = LoggerFactory.getLogger(BatchCallbackApi.class);

    private final Map<String, String> callbacks = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, false) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > KEPT;
        }
    });

    @PostMapping(value = "/batches/{batchId}/callback", consumes = MediaType.ALL_VALUE)
    public ResponseEntity<Void> receive(@PathVariable String batchId, @RequestBody(required = false) String body) {
        logger.info("Batch callback received for {}: {}", batchId, body);
        callbacks.put(batchId, body == null ? "" : body);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/batches/{batchId}/callback", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> last(@PathVariable String batchId) {
        String body = callbacks.get(batchId);
        return body == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(body);
    }
}
