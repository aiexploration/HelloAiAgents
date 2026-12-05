@N6
Feature: Prepwise is up and running
  Families can only practise when Prepwise is available, so it tells us
  when it is ready and greets anyone who opens it.

  @api
  Scenario: Prepwise reports that it is ready
    When someone checks whether Prepwise is ready
    Then Prepwise says it is ready

  @ui
  Scenario: A visitor opens Prepwise
    When a visitor opens Prepwise
    Then they see the Prepwise name
