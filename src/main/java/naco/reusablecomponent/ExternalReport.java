package naco.reusablecomponent;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;

public class ExternalReport {

    private static ExtentReports extent;
    private static ExtentSparkReporter sparkReporter;
    private static String reportName;

 //   public static ExtentReports getReportObject() {
    	
    	  public static synchronized void setSuiteFile(String suiteFile) {
    	        if (reportName == null && suiteFile != null && !suiteFile.isEmpty()) {
    	            String file = java.nio.file.Paths.get(suiteFile).getFileName().toString();
    	            reportName = file.replaceFirst("(?i)\\.xml$", "");
    	        }
    	    }

    	    /**
    	     * Report file name without extension: named after the suite xml that was run
    	     * (testng.xml -> testng.html, testng-firefox.xml -> testng-firefox.html).
    	     * Can be overridden with env REPORT_NAME or -DreportName.
    	     */
    	    public static synchronized String getReportName() {
    	        String name = System.getenv("REPORT_NAME");
    	        if (name == null || name.isEmpty()) {
    	            name = System.getProperty("reportName");
    	        }
    	        if (name != null && !name.isEmpty()) {
    	            return name;
    	        }
    	        return reportName != null ? reportName : "testng";
    	    }
    	    public static ExtentSparkReporter getSparkReporter() {
    	    	        getReportObject();
    	    	        return sparkReporter;
    	    	    }
    	    
    	    public static ExtentReports getReportObject() {

    	        if (extent == null) {

    	            String path = System.getProperty("user.dir") + "/test-output/" + getReportName() + ".html";

    	            ExtentSparkReporter reporter = new ExtentSparkReporter(path);
    	            sparkReporter = reporter;
    	            reporter.config().setReportName("Automation NACO county result");
    	            reporter.config().setDocumentTitle("TestResult");
    	            reporter.config().setTimelineEnabled(true);
    	            reporter.config().setTheme(Theme.STANDARD);

    	            extent = new ExtentReports();
    	            extent.attachReporter(reporter);

    	            ConfigReader config = new ConfigReader();
    	            extent.setSystemInfo("Tester", "Athirai");
    	            extent.setSystemInfo("Browser", config.getBrowser());
    	            extent.setSystemInfo("Link check", config.getLinkCheck());
    	            if (config.getBrowserVersion() != null) {
    	                extent.setSystemInfo("Pinned browser version", config.getBrowserVersion());
    	            }
    	        }

    	        return extent;
    	    }
    	}
    

     /*   if (extent == null) {

            // Read report name from environment variable first
            String reportName = System.getenv("REPORT_NAME");
            if (reportName == null || reportName.isEmpty()) {
                reportName = System.getProperty("reportName", "TestngExtentReport");
            }

            String path = System.getProperty("user.dir") + "/test-output/" + reportName + ".html";

            ExtentSparkReporter reporter = new ExtentSparkReporter(path);
            reporter.config().setReportName("Automation NACO county result");
            reporter.config().setDocumentTitle("TestResult");
            reporter.config().setTimelineEnabled(true);
            reporter.config().setTheme(Theme.STANDARD);

            extent = new ExtentReports();
            extent.attachReporter(reporter);

            // Read browser from environment variable first
            String browser = System.getenv("BROWSER");
            if (browser == null || browser.isEmpty()) {
                browser = System.getProperty("browser", "unknown");
            }

            extent.setSystemInfo("Tester", "Athirai");
            extent.setSystemInfo("Browser", browser);
        }

        return extent;
    }
}

	
	
//  String path = System.getProperty("user.dir")+"/Extentreports/index.html";
	
*/
