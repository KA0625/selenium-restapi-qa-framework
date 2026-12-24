package naco.reusablecomponent;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.qameta.allure.FileSystemResultsWriter;
import io.qameta.allure.model.Attachment;
import io.qameta.allure.model.Label;
import io.qameta.allure.model.Stage;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import naco.api.WebsiteResult;
import naco.reusablecomponent.listeners.ListenersFailureCategory;

/**
 * Turns the JSON results of all VMs into the input of one Allure report.
 *
 * Usage: ReportMerger &lt;input folder&gt; &lt;Allure results folder&gt; [expected number of JSON files]
 *
 * The report itself is made by: allure generate &lt;Allure results folder&gt; --single-file
 */
public class ReportMerger {

    public static void main(String[] args) throws IOException {
        Path input = Paths.get(args[0]);
        Path output = Paths.get(args[1]);

        List<Path> files;
        try (Stream<Path> walk = Files.walk(input)) {
            files = walk.filter(f -> f.toString().endsWith(".json")).sorted().collect(Collectors.toList());
        }
        if (files.isEmpty()) {
            throw new IllegalStateException("No JSON results found in " + input.toAbsolutePath());
        }

        ObjectMapper mapper = new ObjectMapper();
        List<TestResultJson> results = new ArrayList<>();
        for (Path file : files) {
            List<TestResultJson> part = Arrays.asList(mapper.readValue(file.toFile(), TestResultJson[].class));
            System.out.println(file.getFileName() + ": " + part.size() + " results");
            results.addAll(part);
        }
        int expected = args.length > 2 ? Integer.parseInt(args[2]) : files.size();
        if (files.size() < expected) {
            // GitHub Actions shows this line as a warning on the run page
            System.out.println("::warning::Only " + files.size() + " of " + expected + " VMs delivered results. The report is incomplete.");
        }

        Files.createDirectories(output);
        FileSystemResultsWriter writer = new FileSystemResultsWriter(output);
        StateSummary summary = new StateSummary();
        for (TestResultJson r : results) {
            writer.write(toAllure(r, writer));
            summary.add(r);
        }
        writeCategories(output, mapper);
        writeEnvironment(output, results, summary, files.size() + " of " + expected);
        System.out.println("Wrote " + results.size() + " Allure results from " + files.size() + " files to " + output.toAbsolutePath());
    }

    private static TestResult toAllure(TestResultJson r, FileSystemResultsWriter writer) {
        List<Label> labels = new ArrayList<>();
        labels.add(label("parentSuite", r.state == null ? "Other" : r.state));   // Suites tab: one group per state
        labels.add(label("epic", r.browser));                                    // Behaviors tab: browser, then VM
        labels.add(label("feature", r.suite));
        labels.add(label("host", r.suite));                                      // Timeline tab: VM, then state
        labels.add(label("thread", r.state == null ? "Other" : r.state));

        TestResult test = new TestResult()
                .setUuid(UUID.randomUUID().toString())
                .setHistoryId(r.suite + " " + r.name)
                .setFullName(r.suite + " " + r.name)
                .setName(displayName(r.name))
                .setLabels(labels)
                .setStage(Stage.FINISHED)
                .setStart(r.startTime)
                .setStop(r.endTime)
                .setStatus(statusOf(r.status));

        for (TestResultJson.LogLine line : r.logs) {
            if (line.details != null && line.details.startsWith(WebsiteResult.HTML_START)) {
                test.setDescriptionHtml(line.details);
                continue;
            }
            test.getSteps().add(new StepResult().setName(line.details).setStatus(statusOf(line.status))
                    .setStage(Stage.FINISHED).setStart(line.time).setStop(line.time));
            if (line.status.equals("FAIL")) {
                // the Categories tab groups equal messages: failure label, then state, then the counties
                String message = r.category + (r.state == null ? "" : " (" + r.state + ")");
                test.setStatusDetails(new StatusDetails().setMessage(message).setTrace(line.details));
            }
        }
        if (r.screenshot != null) {
            byte[] image = Base64.getDecoder().decode(r.screenshot.substring(r.screenshot.indexOf(',') + 1));
            String file = UUID.randomUUID() + "-attachment.jpg";
            writer.write(file, new ByteArrayInputStream(image));
            test.getAttachments().add(new Attachment().setName(r.screenshotTitle).setType("image/jpeg").setSource(file));
        }
        return test;
    }

    /** "validateCounty - [LA, Allen Parish, LA, 22003]" becomes "Allen Parish, LA"; other names stay as they are. */
    private static String displayName(String name) {
        return name.replaceFirst("^\\w+ - \\[[A-Z]{2}, (.+), \\d{5}\\]$", "$1");
    }

    private static Status statusOf(String status) {
        if (status.equals("FAIL")) return Status.FAILED;
        if (status.equals("SKIP")) return Status.SKIPPED;
        return Status.PASSED;
    }

    private static Label label(String name, String value) {
        return new Label().setName(name).setValue(value);
    }

    /** Categories tab: one entry per failure label. */
    private static void writeCategories(Path output, ObjectMapper mapper) throws IOException {
        List<Map<String, Object>> categories = new ArrayList<>();
        for (ListenersFailureCategory c : ListenersFailureCategory.values()) {
            Map<String, Object> category = new LinkedHashMap<>();
            category.put("name", c.label());
            category.put("matchedStatuses", Arrays.asList("failed"));
            category.put("messageRegex", Pattern.quote(c.label()) + ".*");
            categories.add(category);
        }
        mapper.writeValue(output.resolve("categories.json").toFile(), categories);
    }

    /** Environment box on the overview page: run information and one line per state. */
    private static void writeEnvironment(Path output, List<TestResultJson> results, StateSummary summary, String vms) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("Tester = Athirai");
        lines.add("Browsers = " + String.join(", ", results.stream().map(r -> r.browser).collect(Collectors.toCollection(TreeSet::new))));
        lines.add("VMs = " + vms);
        summary.lines().forEach((state, line) -> lines.add(state + " = " + line));
        Files.write(output.resolve("environment.properties"), lines);
    }
}
