package naco.reusablecomponent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.model.Log;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Combines the JSON results of all VMs into one Extent report.
 *
 * Usage: ReportMerger &lt;input folder&gt; &lt;output folder&gt; [expected number of JSON files]
 *
 * Writes combined-results.json, extent-report.html and screenshots/ to the output folder.
 * Screenshots stay separate files, so the page is small enough to open.
 */
public class ReportMerger {

    public static void main(String[] args) throws IOException {
        Path input = Paths.get(args[0]);
        Path output = Paths.get(args[1]);

        List<Path> files;
        try (Stream<Path> walk = Files.walk(input)) {
            files = walk.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
        }

        ObjectMapper mapper = new ObjectMapper();
        List<TestResultJson> results = new ArrayList<>();
        Map<String, Path> images = new HashMap<>();
        int jsonFiles = 0;
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (name.endsWith(".json")) {
                List<TestResultJson> part = Arrays.asList(mapper.readValue(file.toFile(), TestResultJson[].class));
                System.out.println(name + ": " + part.size() + " results");
                results.addAll(part);
                jsonFiles++;
            } else if (name.endsWith(".png")) {
                images.put(name, file);
            }
        }
        if (jsonFiles == 0) {
            throw new IllegalStateException("No JSON results found in " + input.toAbsolutePath());
        }
        int expected = args.length > 2 ? Integer.parseInt(args[2]) : jsonFiles;
        if (jsonFiles < expected) {
            // GitHub Actions shows this line as a warning on the run page
            System.out.println("::warning::Only " + jsonFiles + " of " + expected + " VMs delivered results. The report is incomplete.");
        }
        results.sort(Comparator.comparing((TestResultJson r) -> r.suite).thenComparingLong(r -> r.startTime));

        Path screenshots = output.resolve("screenshots");
        Files.createDirectories(screenshots);
        mapper.writerWithDefaultPrettyPrinter().writeValue(output.resolve("combined-results.json").toFile(), results);

        ExtentSparkReporter spark = ExternalReport.newSparkReporter(output.resolve("extent-report.html").toString());
        ExtentReports extent = new ExtentReports();
        extent.setReportUsesManualConfiguration(true);   // keep the times from the VMs, not the merge time
        extent.attachReporter(spark);
        extent.setSystemInfo("Tester", "Athirai");
        extent.setSystemInfo("Browsers", String.join(", ",
                results.stream().map(r -> r.browser).collect(Collectors.toCollection(TreeSet::new))));
        extent.setSystemInfo("VMs in this report", jsonFiles + " of " + expected);

        StateSummary summary = new StateSummary();
        for (TestResultJson r : results) {
            addTest(extent, r, images, screenshots);
            summary.add(r);
        }
        if (!summary.isEmpty()) {
            spark.config().setJs(summary.script());
        }
        extent.flush();
        System.out.println("Merged " + results.size() + " results from " + jsonFiles + " files into "
                + new File(output.toFile(), "extent-report.html").getAbsolutePath());
    }

    private static void addTest(ExtentReports extent, TestResultJson r, Map<String, Path> images, Path screenshots)
            throws IOException {
        ExtentTest test = extent.createTest(r.name).assignDevice(r.suite);   // Device tab = one entry per VM
        if (r.category != null) {
            test.assignCategory(r.category);
        }
        for (TestResultJson.LogLine line : r.logs) {
            test.log(Status.valueOf(line.status), line.details);
        }
        List<Log> logs = test.getModel().getLogs();
        for (int i = 0; i < logs.size(); i++) {
            logs.get(i).setTimestamp(new Date(r.logs.get(i).time));
        }
        Path image = r.screenshot == null ? null : images.get(r.screenshot);
        if (image != null) {
            Files.copy(image, screenshots.resolve(r.screenshot), StandardCopyOption.REPLACE_EXISTING);
            test.addScreenCaptureFromPath("screenshots/" + r.screenshot, "Failure Screenshot: " + r.category);
        }
        test.getModel().setStartTime(new Date(r.startTime));
        test.getModel().setEndTime(new Date(r.endTime));
    }
}
