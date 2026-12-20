Feature: County Website Validation for SC

  Background:
    Given User fetches state codes from database
    And User retrieves county and fips for state "SC" from County Explorer page

  Scenario Outline: Validate county <county>
    When User validates website for county "<county>"
    Then County website should be up

    Examples:
      | county |
      | Abbeville County, SC |
      | Aiken County, SC |
      | Allendale County, SC |
      | Anderson County, SC |
      | Bamberg County, SC |
      | Barnwell County, SC |
      | Beaufort County, SC |
      | Berkeley County, SC |
      | Calhoun County, SC |
      | Charleston County, SC |
      | Cherokee County, SC |
      | Chester County, SC |
      | Chesterfield County, SC |
      | Clarendon County, SC |
      | Colleton County, SC |
      | Darlington County, SC |
      | Dillon County, SC |
      | Dorchester County, SC |
      | Edgefield County, SC |
      | Fairfield County, SC |
      | Florence County, SC |
      | Georgetown County, SC |
      | Greenville County, SC |
      | Greenwood County, SC |
      | Hampton County, SC |
      | Horry County, SC |
      | Jasper County, SC |
      | Kershaw County, SC |
      | Lancaster County, SC |
      | Laurens County, SC |
      | Lee County, SC |
      | Lexington County, SC |
      | McCormick County, SC |
      | Marion County, SC |
      | Marlboro County, SC |
      | Newberry County, SC |
      | Oconee County, SC |
      | Orangeburg County, SC |
      | Pickens County, SC |
      | Richland County, SC |
      | Saluda County, SC |
      | Spartanburg County, SC |
      | Sumter County, SC |
      | Union County, SC |
      | Williamsburg County, SC |
      | York County, SC |
