package naco.reusablecomponent.listeners;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import org.openqa.selenium.WebDriver;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;

import naco.reusablecomponent.BaseTest;
import naco.reusablecomponent.ExternalReport;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
public class Listeners extends BaseTest implements ITestListener, ISuiteListener {

    public static ThreadLocal<ExtentTest> test = new ThreadLocal<>();
    private ExtentReports extent;

    /** One row of the state summary table. */
    private static class StateRow {
        int pass, totalFail, skip;
        long firstStart = Long.MAX_VALUE, lastEnd;
        final Map<ListenersFailureCategory, Integer> fails = new ConcurrentHashMap<>();
    }
    private static final Map<String, StateRow> STATE_ROWS = new ConcurrentHashMap<>();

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
        recordState(result, "PASS", null);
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
        recordState(result, "FAIL", category);
        attachFailureScreenshot(result, category);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (test.get() == null) {
            test.set(ext().createTest(result.getMethod().getMethodName()));
        }
        test.get().log(Status.SKIP, "Test Skipped");
        recordState(result, "SKIP", null);
    }

    @Override
    public void onFinish(ITestContext context) {
        ext().flush();
    }

    /** Runs once after all tests: adds the state summary table to the report dashboard. */
    @Override
    public void onFinish(ISuite suite) {
        if (!STATE_ROWS.isEmpty()) {
            ExternalReport.getSparkReporter().config().setJs(summaryScript());
        }
        ext().flush();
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

    private void recordState(ITestResult result, String outcome, ListenersFailureCategory category) {
        String state = stateOf(result);
        if (state == null) return;
        STATE_ROWS.compute(state, (k, row) -> {
            if (row == null) row = new StateRow();
            if (outcome.equals("PASS")) row.pass++;
            else if (outcome.equals("SKIP")) row.skip++;
            else {
                row.totalFail++;
                row.fails.merge(category, 1, Integer::sum);
            }
            row.firstStart = Math.min(row.firstStart, result.getStartMillis());
            row.lastEnd = Math.max(row.lastEnd, result.getEndMillis());
            return row;
        });
    }

    /**
     * Opens the failed county website in the test's browser and attaches a screenshot.
     * The browser is shared by the parallel DataProvider rows, so one failure at a time (synchronized).
     * No screenshot when there is no website (NACO API Error, No Website Listed).
     */
    private void attachFailureScreenshot(ITestResult result, ListenersFailureCategory category) {
        Object instance = result.getInstance();
        WebDriver d = (instance instanceof BaseTest) ? ((BaseTest) instance).driver : null;
        Object website = result.getAttribute(ListenersFailureCategory.WEBSITE_ATTRIBUTE);
        if (d == null || website == null) return;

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
                getScreenshot("FAIL_" + name + "_" + System.currentTimeMillis(), d);   // copy in screenshots/
            } catch (Exception e) {
                System.err.println("Could not take failure screenshot: " + e.getMessage());
            }

        }
    }

    /** Builds the summary table (State | each category | Fail | Pass | Skipped | Time) and the script that shows it. */
    private String summaryScript() {
        StringBuilder html = new StringBuilder();
        html.append("<div class='card' style='margin:15px'><div class='card-header'><h6 class='m-0'>State summary</h6></div>")
            .append("<div class='card-body p-0'><table class='table table-sm m-0'><thead><tr><th>State</th>");
        for (ListenersFailureCategory c : ListenersFailureCategory.values()) html.append("<th>").append(c.label()).append("</th>");
        html.append("<th>Fail</th><th>Pass</th><th>Skipped</th><th>Time taken</th></tr></thead><tbody>");

        for (Map.Entry<String, StateRow> e : new TreeMap<>(STATE_ROWS).entrySet()) {
            StateRow r = e.getValue();
            html.append("<tr><td>").append(e.getKey()).append("</td>");
            for (ListenersFailureCategory c : ListenersFailureCategory.values()) html.append("<td>").append(r.fails.getOrDefault(c, 0)).append("</td>");
            html.append("<td>").append(r.totalFail).append("</td><td>").append(r.pass).append("</td><td>")
                .append(r.skip).append("</td><td>").append(duration(r.lastEnd - r.firstStart)).append("</td></tr>");
        }
        html.append("</tbody></table></div></div>");

        String js = html.toString().replace("\\", "\\\\").replace("'", "\\'");
        return "document.addEventListener('DOMContentLoaded', function () {"
                + " var host = document.querySelector('.dashboard-view') || document.body;"
                + " var box = document.createElement('div'); box.innerHTML = '" + js + "';"
                + " host.appendChild(box); });";
    }

    private static String duration(long millis) {
        long sec = Math.max(0, millis) / 1000;
        return (sec / 60) + "m " + (sec % 60) + "s";
    }
}
