package naco.reusablecomponent;

import java.util.ArrayList;
import java.util.List;

/** One test result as it is written to test-output/&lt;suite&gt;.json. Times are epoch milliseconds. */
public class TestResultJson {

    /** Suite file that ran the test, e.g. testng-chrome-1. On GitHub Actions each VM runs one suite file. */
    public String suite;
    public String browser;
    public String name;
    /** Two-letter state code, or null. */
    public String state;
    /** PASS, FAIL or SKIP. */
    public String status;
    /** Failure label, or null when the test did not fail. */
    public String category;
    public long startTime;
    public long endTime;
    public List<LogLine> logs = new ArrayList<>();
    /** Failure screenshot as a base64 data URI (JPEG), or null. */
    public String screenshot;
    /** What the browser saw, for example "Opened in browser", or null. */
    public String screenshotTitle;

    public static class LogLine {
        public long time;
        public String status;
        public String details;
    }
}
