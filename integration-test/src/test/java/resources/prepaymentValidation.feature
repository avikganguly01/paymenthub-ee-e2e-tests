Feature: Prepayment validation (GovStack Payments BB 9.1.2, PHEE-491)

  # POST /batchtransactions/validation takes what POST /batchtransactions takes and reports which instructions paying
  # them would refuse, without starting a batch. The file needs no data in the deployment: a row the intake checks
  # refuse, a row with a mode nothing knows, and a MOJALOOP row, whose payee the switch checks only when it is paid.
  @gov
  Scenario: PV-001 Prepayment validation names the instructions that would fail, and counts the unchecked one
    Given I have the demo csv file "prepayment-validation.csv"
    And I have tenant as "paymentBB2"
    And I generate clientCorrelationId
    When I call the prepayment validation endpoint with expected status of 200
    Then the prepayment validation counts 3 instructions, 2 failed and 1 unchecked
    And the prepayment validation fails instruction "pv-bad-amount" with reason code "AM12"
    And the prepayment validation fails instruction "pv-bad-mode" with reason code "AG03"

  @gov
  Scenario: PV-002 Prepayment validation without a tenant is refused
    Given I have the demo csv file "prepayment-validation.csv"
    And I generate clientCorrelationId
    When I call the prepayment validation endpoint without a tenant with expected status of 400
