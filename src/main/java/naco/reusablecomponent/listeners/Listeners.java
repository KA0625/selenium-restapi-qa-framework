

package naco.reusablecomponent.listeners;


import org.openqa.selenium.WebDriver;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;


import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.ISuite;
import org.testng.ISuiteListener;


import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;

import naco.reusablecomponent.BaseTest;
import naco.reusablecomponent.ExternalReport;

public class Listeners extends BaseTest implements ITestListener,ISuiteListener {

    public static ThreadLocal<ExtentTest> test = new ThreadLocal<>();
   private ExtentReports extent;
   
   
   private static class StateRow {
       int pass, Totalfail, skip;
       long firstStart = Long.MAX_VALUE, lastEnd;
       final Map<String, Integer> tags = new java.util.HashMap<>();
   }
   private static final Map<String, StateRow> STATE_ROWS = new ConcurrentHashMap<>();
   /** The failure tags (columns of the table), as given by friendlyFailureLabel. */
   private static final String[] KNOWN_TAGS = {
           "Website Down / Unreachable", "Timeout", "SSL / Certificate Error", "Assertion Failure", "Test Failure" };
   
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

    //    ExtentTest extentTest = extent.createTest(testName);
        ExtentTest extentTest = ext().createTest(testName);
        String state = stateOf(result);
               if (state != null) {
                  extentTest.assignCategory(state);
              }
                 test.set(extentTest);
             }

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
    	
    private void recordState(ITestResult result, String outcome, String tag) {
        String state = stateOf(result);
        if (state == null) return;
        STATE_ROWS.compute(state, (k, row) -> {
            if (row == null) row = new StateRow();
            if (outcome.equals("PASS")) row.pass++;
            else if (outcome.equals("SKIP")) row.skip++;
            else {
                row.Totalfail++;
                row.tags.merge(tag, 1, Integer::sum);
            }
            row.firstStart = Math.min(row.firstStart, result.getStartMillis());
            row.lastEnd = Math.max(row.lastEnd, result.getEndMillis());
            return row;
        });
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        test.get().log(Status.PASS, "Test Passed");
        recordState(result, "PASS", null);
    }

   
    @Override
    public void onTestFailure(ITestResult result) {

        // Ensure an ExtentTest exists for this thread
        if (test.get() == null) {
            ExtentTest fallback = ext().createTest(result.getMethod().getMethodName() + " (Auto-created)");
            test.set(fallback);
        }

        // Original throwable from TestNG
        Throwable original = result.getThrowable();

        // 1) Classify into a friendly label
        String friendlyLabel = friendlyFailureLabel(original);
        recordState(result, "TotalFAIL", friendlyLabel);

        // 2) Log friendly label as the main failure message
        test.get().log(Status.FAIL, "**" + friendlyLabel + "**");

        // 3) Attach original exception details as a warning/info (keeps stacktrace for debugging)
        if (original != null) {
          

            // Convert stacktrace to string and log it (so it's searchable in the report)
            StringBuilder sb = new StringBuilder();
            for (StackTraceElement el : original.getStackTrace()) {
                sb.append(el.toString()).append("\n");
            }
            test.get().warning("Original stacktrace:\n" + sb.toString());
        }

        // 4) Optionally assign a category so you can filter by failure type in Extent UI
        try {
            test.get().assignCategory(friendlyLabel);
        } catch (Exception ignore) {
            // assignCategory may not be available in older Extent versions; ignore if not supported
        }
        attachFailureScreenshot(result, friendlyLabel);
        // 5) Report the failure to Extent using a new Throwable that contains only the friendly label.
        // This prevents Extent from showing the original exception class as the failure type.
        test.get().fail(new Exception(friendlyLabel));
    }
    private String friendlyFailureLabel(Throwable t) {
        if (t == null) return "Failure";

        String raw = t.getMessage() == null ? "" : t.getMessage().toLowerCase();

        // Chrome net:: errors (map to Website Down)
        if (raw.contains("net::err_connection_timed_out") ||
            raw.contains("err_connection_timed_out") ||
            raw.contains("err_name_not_resolved") ||
            raw.contains("err_connection_refused") ||
            raw.contains("err_connection_closed") ||
            raw.contains("err_connection_reset") ||
            raw.contains("unknownhostexception") ||
            raw.contains("no route to host")) {
            return "Website Down / Unreachable";
        }

       

        // SSL / certificate
        if (raw.contains("ssl") || raw.contains("certificate") || raw.contains("handshake")) {
            return "SSL / Certificate Error";
        }
        
        // Timeouts
        if (raw.contains("timeout") || raw.contains("timed out") || raw.contains("timeoutexception")) {
            return "Timeout";
        }

        // Assertion failures from tests
        if (t instanceof AssertionError || raw.contains("assert")) {
            return "Assertion Failure";
        }

        // Default fallback
        return "Test Failure";
    }


    @Override
    public void onTestSkipped(ITestResult result) {
        if (test.get() == null) {
            ExtentTest fallback = ext().createTest(result.getMethod().getMethodName() + " (Skipped)");
            test.set(fallback);
        }
        test.get().log(Status.SKIP, "Test Skipped");
        recordState(result, "SKIP", null);
    }

    @Override
    public void onFinish(ITestContext context) {
        ext().flush();
    }
    private void attachFailureScreenshot(ITestResult result, String label) {
        try {
            ExtentTest t = test.get();
            if (t == null) return;
            boolean alreadyHasShot = t.getModel().getLogs().stream().anyMatch(l -> l.getMedia() != null);
            if (alreadyHasShot) return;

            Object instance = result.getInstance();
            WebDriver d = (instance instanceof BaseTest) ? ((BaseTest) instance).driver : null;
            if (d == null) return;

            String name = (result.getMethod().getMethodName() + "_" + Arrays.toString(result.getParameters()))
                    .replaceAll("[^A-Za-z0-9._-]+", "_");
            if (name.length() > 90) name = name.substring(0, 90);
            String path = getScreenshot("FAIL_" + name + "_" + System.currentTimeMillis(), d);
            t.addScreenCaptureFromPath(path, "Failure Screenshot: " + label);
        } catch (Exception e) {
            // the browser may be gone or showing a blocking alert; the failure itself is still reported
            System.err.println("Could not take failure screenshot: " + e.getMessage());
        }
    }

    /** Runs once after all tests: adds the per-state summary table to the report dashboard. */
    @Override
    public void onFinish(ISuite suite) {
        try {
            ExternalReport.getSparkReporter().config().setJs(summaryScript());
        } catch (Exception e) {
            System.err.println("Could not add summary tables: " + e.getMessage());
        }
        ext().flush();
    }
    private String summaryScript() {
        StringBuilder html = new StringBuilder();
        html.append("<div class='card' style='margin:15px'><div class='card-header'><h6 class='m-0'>State summary</h6></div>")
            .append("<div class='card-body p-0'><table class='table table-sm m-0'><thead><tr><th>State</th>");
        for (String tag : KNOWN_TAGS) html.append("<th>").append(esc(tag)).append("</th>");
        html.append("<th>Fail</th><th>Pass</th><th>Skipped</th><th>Time taken</th></tr></thead><tbody>");

        for (Map.Entry<String, StateRow> e : new TreeMap<>(STATE_ROWS).entrySet()) {
            StateRow r = e.getValue();
            html.append("<tr><td>").append(esc(e.getKey())).append("</td>");
            for (String tag : KNOWN_TAGS) html.append("<td>").append(r.tags.getOrDefault(tag, 0)).append("</td>");
            html.append("<td>").append(r.Totalfail).append("</td><td>").append(r.pass).append("</td><td>")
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

    private static String esc(String t) {
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}



