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
import com.aventstack.extentreports.model.Media;
import com.aventstack.extentreports.model.ScreenCapture;
import com.fasterxml.jackson.databind.ObjectMapper;

import naco.api.WebsiteResult;
import naco.reusablecomponent.BaseTest;
import naco.reusablecomponent.BrowserCheck;
import naco.reusablecomponent.ConfigReader;
import naco.reusablecomponent.ExternalReport;
import naco.reusablecomponent.StateSummary;
import naco.reusablecomponent.TestResultJson;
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

        // the category was stored by CountyWebsiteCheck; anything else is an Assertion Fail
        Object stored = result.getAttribute(ListenersFailureCategory.ATTRIBUTE);
        ListenersFailureCategory category = (stored instanceof ListenersFailureCategory) ? (ListenersFailureCategory) stored : ListenersFailureCategory.ASSERTION_FAIL;

        String message = result.getThrowable() == null ? category.label() : result.getThrowable().getMessage();
        test.get().assignCategory(category.label());   // the only tag: the error category
        test.get().log(Status.FAIL, message);

        Object details = result.getAttribute(ListenersFailureCategory.RESULT_ATTRIBUTE);
        Media screenshot = null;
        if (category.needsBrowserCheck()) {
            screenshot = attachBrowserCheck(result);
        } else if (details instanceof WebsiteResult) {
            test.get().info(((WebsiteResult) details).toHtml());
        }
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
    private void recordResult(ITestResult result, String outcome, ListenersFailureCategory category, Media screenshot) {
        TestResultJson json = new TestResultJson();
        json.suite = ExternalReport.getReportName();
        json.browser = new ConfigReader().getBrowser();
        json.name = test.get().getModel().getName();
        json.state = stateOf(result);
        json.status = outcome;
        json.category = category == null ? null : category.label();
        json.startTime = result.getStartMillis();
        json.endTime = result.getEndMillis();
        if (screenshot != null) {
            json.screenshot = ((ScreenCapture) screenshot).getBase64();
            json.screenshotTitle = screenshot.getTitle();
        }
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

    /** Attaches the browser check of an unclear failure to the Extent test. Returns the screenshot (base64, no image file), or null. */
    private Media attachBrowserCheck(ITestResult result) {
        Object instance = result.getInstance();
        WebDriver d = (instance instanceof BaseTest) ? ((BaseTest) instance).driver : null;
        Object website = result.getAttribute(ListenersFailureCategory.WEBSITE_ATTRIBUTE);
        if (d == null || website == null) return null;

        BrowserCheck check = BrowserCheck.open(d, website.toString());
        if (check == null) return null;
        test.get().addScreenCaptureFromBase64String(check.image, check.title);
        List<Media> media = test.get().getModel().getMedia();
        return media.get(media.size() - 1);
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
}
