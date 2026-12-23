package naco.reusablecomponent.listeners;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.WebDriver;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.model.Log;
import com.fasterxml.jackson.databind.ObjectMapper;

import naco.reusablecomponent.BaseTest;
import naco.reusablecomponent.ConfigReader;
import naco.reusablecomponent.ExternalReport;
import naco.reusablecomponent.StateSummary;
import naco.reusablecomponent.TestResultJson;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
public class Listeners extends BaseTest implements ITestListener, ISuiteListener {

    public static ThreadLocal<ExtentTest> test = new ThreadLocal<>();
    private ExtentReports extent;

    private static final StateSummary SUMMARY = new StateSummary();
    /** All results of this run; written to test-output/<suite>.json. */
    private static final List<TestResultJson> RESULTS = new ArrayList<>();

    private ExtentReports ext() {
        if (extent == null) {
            extent = ExternalReport.getReportObject();
        }
        return extent;
    }

    @Override
    public void onStart(ISuite suite) {
        ExternalReport.setSuiteFile(suite.getXmlSuite().getFileName());   // e.g. testng.xml -> test-output/testng.html
        ext();
    }

    @Override
    public void onTestStart(ITestResult result) {
        String testName = result.getMethod().getMethodName();
        Object[] params = result.getParameters();
        if (params != null && params.length > 0) {
            testName += " - " + Arrays.toString(params);
        }
        test.set(ext().createTest(testName));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        test.get().log(Status.PASS, "Test Passed");
        recordResult(result, "PASS", null, null);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        if (test.get() == null) {
            test.set(ext().createTest(result.getMethod().getMethodName()));
        }

        // the category was stored by CountyWebsiteCheck; anything else is a Test Failure
        Object stored = result.getAttribute(ListenersFailureCategory.ATTRIBUTE);
        ListenersFailureCategory category = (stored instanceof ListenersFailureCategory) ? (ListenersFailureCategory) stored : ListenersFailureCategory.TEST_FAILURE;

        String message = result.getThrowable() == null ? category.label() : result.getThrowable().getMessage();
        test.get().assignCategory(category.label());   // the only tag: the error category
        test.get().log(Status.FAIL, message);
        String screenshot = attachFailureScreenshot(result, category);
        recordResult(result, "FAIL", category, screenshot);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (test.get() == null) {
            test.set(ext().createTest(result.getMethod().getMethodName()));
        }
        test.get().log(Status.SKIP, "Test Skipped");
        recordResult(result, "SKIP", null, null);
    }

    @Override
    public void onFinish(ITestContext context) {
        ext().flush();
        writeJson();
    }

    /** Runs once after all tests: adds the state summary table to the report dashboard. */
    @Override
    public void onFinish(ISuite suite) {
        if (!SUMMARY.isEmpty()) {
            ExternalReport.getSparkReporter().config().setJs(SUMMARY.script());
        }
        ext().flush();
        writeJson();
    }

    // ------------------------------------------------------------------ helpers

    /** First test parameter when it is a two-letter state code (e.g. "OR"). */
    private String stateOf(ITestResult result) {
        Object[] params = result.getParameters();
        if (params == null || params.length == 0) return null;
        Object first = params[0];
        if (first instanceof Map) {
            first = ((Map<?, ?>) first).get("state");
        }
        if (first instanceof String && ((String) first).matches("[A-Z]{2}")) {
            return (String) first;
        }
        return null;
    }

    /** Adds the finished test to the state summary and to the JSON results. */
    private void recordResult(ITestResult result, String outcome, ListenersFailureCategory category, String screenshot) {
        TestResultJson json = new TestResultJson();
        json.suite = ExternalReport.getReportName();
        json.browser = new ConfigReader().getBrowser();
        json.name = test.get().getModel().getName();
        json.state = stateOf(result);
        json.status = outcome;
        json.category = category == null ? null : category.label();
        json.startTime = result.getStartMillis();
        json.endTime = result.getEndMillis();
        json.screenshot = screenshot;
        for (Log log : test.get().getModel().getLogs()) {
            TestResultJson.LogLine line = new TestResultJson.LogLine();
            line.time = log.getTimestamp().getTime();
            line.status = log.getStatus().name();
            line.details = log.getDetails();
            json.logs.add(line);
        }
        SUMMARY.add(json);
        synchronized (RESULTS) {
            RESULTS.add(json);
        }
    }

    private void writeJson() {
        File file = new File(System.getProperty("user.dir") + "/test-output/" + ExternalReport.getReportName() + ".json");
        file.getParentFile().mkdirs();
        synchronized (RESULTS) {
            try {
                new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(file, RESULTS);
            } catch (IOException e) {
                System.err.println("Could not write JSON results: " + e.getMessage());
            }
        }
    }

    /**
     * Opens the failed county website in the test's browser and attaches a screenshot.
     * The browser is shared by the parallel DataProvider rows, so one failure at a time (synchronized).
     * No screenshot when there is no website (NACO API Error, No Website Listed).
     * Returns the file name in screenshots/, or null.
     */
    private String attachFailureScreenshot(ITestResult result, ListenersFailureCategory category) {
        Object instance = result.getInstance();
        WebDriver d = (instance instanceof BaseTest) ? ((BaseTest) instance).driver : null;
        Object website = result.getAttribute(ListenersFailureCategory.WEBSITE_ATTRIBUTE);
        if (d == null || website == null) return null;

        synchronized (d) {
            try {
                try {
                    d.get(website.toString());
                } catch (Exception pageError) {
                    // DNS / timeout error pages can still be captured
                }
                String name = Arrays.toString(result.getParameters()).replaceAll("[^A-Za-z0-9._-]+", "_");
                String base64 = ((TakesScreenshot) d).getScreenshotAs(OutputType.BASE64);
                test.get().addScreenCaptureFromBase64String(base64, "Failure Screenshot: " + category.label());

               // String name = visibleParams(result).replaceAll("[^A-Za-z0-9._-]+", "_");
                return new File(getScreenshot("FAIL_" + name + "_" + System.currentTimeMillis(), d)).getName();   // copy in screenshots/
            } catch (Exception e) {
                System.err.println("Could not take failure screenshot: " + e.getMessage());
                return null;
            }

        }
    }

}
