@Pacific @West
Feature: County Website Validation for AK

  Background:
    Given User fetches state codes from database
    And User retrieves county and fips for state "AK" from County Explorer page

  Scenario Outline: Validate county <county>
    When User validates website for county "<county>"
    Then County website should be up

    Examples:
      | county |
      | Aleutians East Borough, AK |
      | Anchorage Borough, AK |
      | Bristol Bay Borough, AK |
      | Denali Borough, AK |
      | Fairbanks North Star Borough, AK |
      | Haines Borough, AK |
      | City and Borough of Juneau, AK |
      | Kenai Peninsula Borough, AK |
      | Ketchikan Gateway Borough, AK |
      | Kodiak Island Borough, AK |
      | Lake And Peninsula Borough, AK |
      | Matanuska-Susitna Borough, AK |
      | North Slope Borough, AK |
      | Northwest Arctic Borough, AK |
      | Petersburg Borough, AK |
      | City and Borough of Sitka, AK |
      | Skagway Borough, AK |
      | City and Borough of Wrangell, AK |
      | City and Borough of Yakutat, AK |
