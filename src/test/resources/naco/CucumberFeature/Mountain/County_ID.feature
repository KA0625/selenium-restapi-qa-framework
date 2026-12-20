Feature: County Website Validation for ID

  Background:
    Given User fetches state codes from database
    And User retrieves county and fips for state "ID" from County Explorer page

  Scenario Outline: Validate county <county>
    When User validates website for county "<county>"
    Then County website should be up

    Examples:
      | county |
      | Ada County, ID |
      | Adams County, ID |
      | Bannock County, ID |
      | Bear Lake County, ID |
      | Benewah County, ID |
      | Bingham County, ID |
      | Blaine County, ID |
      | Boise County, ID |
      | Bonner County, ID |
      | Bonneville County, ID |
      | Boundary County, ID |
      | Butte County, ID |
      | Camas County, ID |
      | Canyon County, ID |
      | Caribou County, ID |
      | Cassia County, ID |
      | Clark County, ID |
      | Clearwater County, ID |
      | Custer County, ID |
      | Elmore County, ID |
      | Franklin County, ID |
      | Fremont County, ID |
      | Gem County, ID |
      | Gooding County, ID |
      | Idaho County, ID |
      | Jefferson County, ID |
      | Jerome County, ID |
      | Kootenai County, ID |
      | Latah County, ID |
      | Lemhi County, ID |
      | Lewis County, ID |
      | Lincoln County, ID |
      | Madison County, ID |
      | Minidoka County, ID |
      | Nez Perce County, ID |
      | Oneida County, ID |
      | Owyhee County, ID |
      | Payette County, ID |
      | Power County, ID |
      | Shoshone County, ID |
      | Teton County, ID |
      | Twin Falls County, ID |
      | Valley County, ID |
      | Washington County, ID |
