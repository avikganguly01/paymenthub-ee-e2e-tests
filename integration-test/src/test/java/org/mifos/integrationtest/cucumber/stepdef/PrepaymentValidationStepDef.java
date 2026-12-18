package org.mifos.integrationtest.cucumber.stepdef;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.specification.RequestSpecification;
import java.io.File;
import org.mifos.integrationtest.common.Utils;
import org.mifos.integrationtest.config.BulkProcessorConfig;
import org.springframework.beans.factory.annotation.Autowired;

/** PHEE-491: GovStack's Prepayment_Validation, POST /batchtransactions/validation on bulk-processor. */
public class PrepaymentValidationStepDef extends BaseStepDef {

    private static final String VALIDATION_ENDPOINT = "/batchtransactions/validation";

    @Autowired
    private BulkProcessorConfig bulkProcessorConfig;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @When("I call the prepayment validation endpoint with expected status of {int}")
    public void callPrepaymentValidation(int expectedStatus) {
        validate(Utils.getDefaultSpec(scenarioScopeState.tenant, scenarioScopeState.clientCorrelationId), expectedStatus);
    }

    @When("I call the prepayment validation endpoint without a tenant with expected status of {int}")
    public void callPrepaymentValidationWithoutTenant(int expectedStatus) {
        RequestSpecification spec = Utils.getDefaultSpec();
        spec.header("X-CorrelationID", scenarioScopeState.clientCorrelationId);
        validate(spec, expectedStatus);
    }

    @Then("the prepayment validation counts {int} instructions, {int} failed and {int} unchecked")
    public void theCounts(int instructions, int failed, int unchecked) throws Exception {
        JsonNode result = objectMapper.readTree(scenarioScopeState.response);
        assertThat(result.path("clientCorrelationId").asText()).isEqualTo(scenarioScopeState.clientCorrelationId);
        assertThat(result.path("numberOfInstructions").asInt()).isEqualTo(instructions);
        assertThat(result.path("numberOfFailedCases").asInt()).isEqualTo(failed);
        assertThat(result.path("failedInstructions")).hasSize(failed);
        assertThat(result.path("numberOfUncheckedCases").asInt()).isEqualTo(unchecked);
    }

    @Then("the prepayment validation fails instruction {string} with reason code {string}")
    public void theFailure(String instructionId, String reasonCode) throws Exception {
        JsonNode failed = objectMapper.readTree(scenarioScopeState.response).path("failedInstructions");
        JsonNode match = null;
        for (JsonNode failure : failed) {
            if (instructionId.equals(failure.path("instructionID").asText())) {
                match = failure;
            }
        }
        assertThat(match).as("instruction %s among the failed ones: %s", instructionId, failed).isNotNull();
        assertThat(match.path("reasonCode").asText()).isEqualTo(reasonCode);
        assertThat(match.path("status").asText()).isEqualTo("RJCT");
        assertThat(match.path("failureReason").asText()).isNotBlank();
    }

    private void validate(RequestSpecification spec, int expectedStatus) {
        File file = new File(Utils.getAbsoluteFilePathToResource(scenarioScopeState.filename));
        scenarioScopeState.response = RestAssured.given(spec).baseUri(bulkProcessorConfig.bulkProcessorContactPoint)
                .contentType("multipart/form-data").multiPart("data", file).expect()
                .spec(new ResponseSpecBuilder().expectStatusCode(expectedStatus).build()).when().post(VALIDATION_ENDPOINT).andReturn()
                .asString();
        logger.info("Prepayment validation response: {}", scenarioScopeState.response);
    }
}
