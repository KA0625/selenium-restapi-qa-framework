package naco.StepDefinitionLatest;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.qameta.allure.Allure;
import io.restassured.response.Response;
import naco.api.RestApiCounty;
import naco.api.WebsiteResult;
import naco.datadriven.DataBaseReader;
import naco.hooks.Hooks;
import naco.pageobject.Page2CountyExpolorerPage;
import naco.reusablecomponent.BrowserCheck;
import naco.reusablecomponent.ConfigReader;
import naco.reusablecomponent.listeners.ListenersFailureCategory;


public class StepDefinitionCucumber {

    private static List<String> stateCodes;                                    
    private static final Map<String, Map<String, String>> COUNTY_FIPS = new HashMap<>();   // state -> (county -> fips)

    private static final Map<String, Integer> LOOKUP_FAILURES = new HashMap<>();   // state -> how often its county list could not be read
    private static final int MAX_LOOKUP_FAILURES = 3;                              // then the other counties of the state do not try again

    private final Hooks hooks;                       // opens the browser (PicoContainer)
    private final RestApiCounty api = new RestApiCounty();

    private String state;
    private String countyName;
    private String website;
    private int status;

    public StepDefinitionCucumber(Hooks hooks) {
        this.hooks = hooks;
    }

    @Given("User fetches state codes from database")
    public void fetch_state_codes() throws Exception {
        if (stateCodes == null) {
            stateCodes = DataBaseReader.getDatafromDB("SELECT StateCode FROM USA");
        }
        assertFalse("No state codes found in the database", stateCodes.isEmpty());
    }

    @And("User retrieves county and fips for state {string} from County Explorer page")
    public void retrieve_counties(String stateCode) {
        state = stateCode;
        Allure.epic(new ConfigReader().getBrowser());   // Behaviors tab: one group per browser
        assertTrue("State " + stateCode + " is not in the database", stateCodes.contains(stateCode));
        if (!COUNTY_FIPS.containsKey(stateCode) && LOOKUP_FAILURES.getOrDefault(stateCode, 0) < MAX_LOOKUP_FAILURES) {
            readCounties(stateCode);
        }
        if (!COUNTY_FIPS.containsKey(stateCode)) {
            fail(ListenersFailureCategory.NACO_INTEGRATION_ERROR.label() + ": the county list of " + stateCode + " could not be read from NACO");
        }
        assertFalse("No counties found on the page for " + stateCode, COUNTY_FIPS.get(stateCode).isEmpty());
    }

    /** Reads and saves the counties of a state. When it fails, this county fails and the next one tries again. */
    private void readCounties(String stateCode) {
        try {
            Page2CountyExpolorerPage p2 = hooks.openExplorer().GoToCountyExplorer();
            p2.toggleclick();
            p2.selectstate(stateCode);
            COUNTY_FIPS.put(stateCode, p2.getcountyfips(stateCode));
        } catch (RuntimeException e) {
            int failures = LOOKUP_FAILURES.merge(stateCode, 1, Integer::sum);
            System.out.println("NACO county list for " + stateCode + " failed, " + failures + " of " + MAX_LOOKUP_FAILURES + ": " + e.getMessage());
            Hooks.closeBrowser();   // the next county tries with a new browser
        }
    }

    @When("User validates website for county {string}")
    public void validate_website(String countyName) {
        this.countyName = countyName;

        // 0. fips for this county, read from the County Explorer page
        String fips = COUNTY_FIPS.get(state).get(countyName);
        if (fips == null) {
            fail(ListenersFailureCategory.NACO_INTEGRATION_ERROR.label() + ": " + countyName + " is not on the County Explorer page");
        }

        // 1. NACO lookup: no response or county not found -> NACO Integration Error
        Response response = null;
        boolean found;
        try {
            response = api.getCounty(fips);
            found = api.isFound(response);
        } catch (Exception e) {
            found = false;
        }
        if (!found) {
            fail(ListenersFailureCategory.NACO_INTEGRATION_ERROR.label() + ": " + countyName);
        }

        // 2. Website link from the NACO JSON: empty -> Website Link Absent
        website = api.getWebsite(response);
        if (website == null || website.isBlank()) {
            fail(ListenersFailureCategory.WEBSITE_LINK_ABSENT.label() + ": " + countyName);
        }

        // 3. Status code of the govt website: anything but 200 fails with its category
        WebsiteResult result = api.checkWebsite(website);
        status = result.status;
        System.out.println("County: " + countyName + " | Status: " + status);
        if (status != 200) {
            ListenersFailureCategory category = ListenersFailureCategory.fromStatus(status);
            showProof(category, result);
            fail(category.label() + ": " + countyName
                    + " | " + website + " | status " + status);
        }
    }

    /** Proof of the failure on the county's Allure page, the same as in the TestNG reports: a browser screenshot or the response details. */
    private void showProof(ListenersFailureCategory category, WebsiteResult result) {
        if (!category.needsBrowserCheck()) {
            Allure.descriptionHtml(result.toHtml());
            return;
        }
        BrowserCheck check = BrowserCheck.open(Hooks.getDriver(), website);
        if (check != null) {
            Allure.descriptionHtml("<b>" + check.title + "</b>");
            Allure.addAttachment(check.title, "text/html", check.toHtml(), "html");   // Allure removes images from a description
        }
    }

    @Then("County website should be up")
    public void county_website_should_be_up() {
        Allure.step(countyName + " | " + website + " | status " + status);
    }
}
