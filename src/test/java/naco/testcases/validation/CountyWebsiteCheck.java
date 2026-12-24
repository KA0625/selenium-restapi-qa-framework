package naco.testcases.validation;

import java.util.function.ToIntFunction;

import org.testng.ITestResult;
import org.testng.Reporter;

import com.aventstack.extentreports.ExtentTest;

import io.restassured.response.Response;
import naco.api.RestApiCounty;
import naco.api.WebsiteResult;
import naco.reusablecomponent.listeners.ListenersFailureCategory;
import naco.reusablecomponent.listeners.Listeners;

/**
 * Test-layer check for one county, shared by the TestNG tests and the Cucumber step.
 * The core (CountyApiClient) only returns data; all pass/fail decisions are made here:
 *
 *   1. NACO response has found == true   else NACO Integration Error
 *   2. County_Website has a value         else Website Link Absent
 *   3. County website status is 200       else FailureCategory.fromStatus(status)
 *
 * A failure throws AssertionError whose message starts with the category label.
 * The FIPS code is never printed.
 */
public class CountyWebsiteCheck {

    private final RestApiCounty api = new RestApiCounty();
    private String website;
    private int status;

    /** Runs the check with the REST status check. */
    public void verify(String countyName, String fips) {
        verify(countyName, fips, link -> {
            WebsiteResult result = api.checkWebsite(link);
            record(ListenersFailureCategory.RESULT_ATTRIBUTE, result);   // the listener shows it when the check fails
            return result.status;
        });
    }

    /** Runs the check with any status checker (the CDP demo passes its own). */
    public void verify(String countyName, String fips, ToIntFunction<String> statusChecker) {
        website = null;

        // 1: NACO must answer with found == true (no response or a non-JSON page also counts as not found)
        Response response = null;
        boolean found;
        try {
            response = api.getCounty(fips);
            found = api.isFound(response);
        } catch (Exception e) {
            found = false;
        }
        if (!found) {
            fail(ListenersFailureCategory.NACO_INTEGRATION_ERROR, countyName);
        }

        // 2: the county must have a website link
        website = api.getWebsite(response);
        if (website == null || website.isBlank()) {
            website = null;
            fail(ListenersFailureCategory.WEBSITE_LINK_ABSENT, countyName);
        }
        record(ListenersFailureCategory.WEBSITE_ATTRIBUTE, website);   // the listener opens this link when a browser check is needed

        // 3: the county website must answer 200
        status = statusChecker.applyAsInt(website);
        log("Status " + status + " for " + website);
        if (status != 200) {
            fail(ListenersFailureCategory.fromStatus(status), countyName + " | " + website + " | status " + status);
        }
    }

    /** The county website that was checked (null if the check stopped before it). */
    public String getWebsite() {
        return website;
    }

    public int getStatus() {
        return status;
    }

    /** Stores the category for the listener, then fails the test with "<label>: <detail>". */
    private static void fail(ListenersFailureCategory category, String detail) {
        record(ListenersFailureCategory.ATTRIBUTE, category);
        throw new AssertionError(category.label() + ": " + detail);
    }

    /** Stores a value on the current TestNG result; does nothing outside a TestNG run (Cucumber). */
    private static void record(String key, Object value) {
        ITestResult result = Reporter.getCurrentTestResult();
        if (result != null) {
            result.setAttribute(key, value);
        }
    }

    private static void log(String message) {
        ExtentTest test = Listeners.test.get();
        if (test != null) {
            test.info(message);
        }
    }
}

