package naco.reusablecomponent;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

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
 * Turns the results of all VMs into the input of one Allure report: the JSON files of TestNG
 * and the Allure results of Cucumber (one folder per VM), grouped the same way.
 *
 * Usage: ReportMerger &lt;input folder&gt; &lt;Allure results folder&gt; [expected number of VMs]
 *
 * The report itself is made by: allure generate &lt;Allure results folder&gt; --single-file
 */
public class ReportMerger {

    public static void main(String[] args) throws IOException {
        Path input = Paths.get(args[0]);
        Path output = Paths.get(args[1]);

        List<Path> files;
        try (Stream<Path> walk = Files.walk(input)) {
            files = walk.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
        }
        Files.createDirectories(output);
        FileSystemResultsWriter writer = new FileSystemResultsWriter(output);
        ObjectMapper mapper = new ObjectMapper();
        List<TestResultJson> results = new ArrayList<>();
        Map<String, Integer> vms = new TreeMap<>();   // VM -> number of results
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (name.endsWith("-result.json")) {                       // Cucumber: one file per county
                String vm = file.toAbsolutePath().getParent().getFileName().toString().replaceFirst("^results-", "");
                results.add(copyCucumberResult(file, vm, output, mapper));
                vms.merge(vm, 1, Integer::sum);
            } else if (name.contains("-attachment")) {                 // Cucumber: screenshots
                Files.copy(file, output.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            } else if (name.startsWith("testng") && name.endsWith(".json")) {
                List<TestResultJson> part = Arrays.asList(mapper.readValue(file.toFile(), TestResultJson[].class));   // TestNG: one file per VM
                for (TestResultJson r : part) {
                    writer.write(toAllure(r, writer));
                }
                results.addAll(part);
                vms.put(name.replaceFirst("\\.json$", ""), part.size());
            }
        }
        if (results.isEmpty()) {
            throw new IllegalStateException("No results found in " + input.toAbsolutePath());
        }
        vms.forEach((vm, count) -> System.out.println(vm + ": " + count + " results"));
        int expected = args.length > 2 ? Integer.parseInt(args[2]) : vms.size();
        if (vms.size() < expected) {
            // GitHub Actions shows this line as a warning on the run page
            System.out.println("::warning::Only " + vms.size() + " of " + expected + " VMs delivered results. The report is incomplete.");
        }

        StateSummary summary = new StateSummary();
        results.forEach(summary::add);
        writeCategories(output);
        writeEnvironment(output, results, summary, vms.size() + " of " + expected);
        System.out.println("Wrote " + results.size() + " Allure results from " + vms.size() + " VMs to " + output.toAbsolutePath());
    }

    /** Copies a Cucumber result with the labels and messages of the TestNG results, so that both have the same groups. */
    private static TestResultJson copyCucumberResult(Path file, String vm, Path output, ObjectMapper mapper) throws IOException {
        ObjectNode test = (ObjectNode) mapper.readTree(file.toFile());
        TestResultJson r = new TestResultJson();
        r.suite = vm;
        r.name = test.path("name").asText().replaceFirst("^Validate county ", "");   // "Allen County, KS"
        r.state = r.name.matches(".*, [A-Z]{2}") ? r.name.substring(r.name.length() - 2) : null;
        r.browser = "chrome";
        for (JsonNode label : test.path("labels")) {
            if (label.path("name").asText().equals("epic")) r.browser = label.path("value").asText();
        }
        r.startTime = test.path("start").asLong();
        r.endTime = test.path("stop").asLong();
        String status = test.path("status").asText();
        r.status = status.equals("passed") ? "PASS" : status.equals("skipped") ? "SKIP" : "FAIL";

        test.put("name", r.name);
        test.set("labels", mapper.valueToTree(labels(r)));
        if (r.status.equals("FAIL")) {
            String message = test.path("statusDetails").path("message").asText();
            r.category = ListenersFailureCategory.ASSERTION_FAIL.label();   // unless the message starts with a label
            for (ListenersFailureCategory c : ListenersFailureCategory.values()) {
                if (message.startsWith(c.label() + ":")) r.category = c.label();
            }
            test.put("status", "failed");
            test.putObject("statusDetails").put("message", groupMessage(r)).put("trace", message);
        }
        mapper.writeValue(output.resolve(file.getFileName()).toFile(), test);
        return r;
    }

    private static List<Label> labels(TestResultJson r) {
        String state = r.state == null ? "Other" : r.state;
        return Arrays.asList(
                label("parentSuite", state),                                     // Suites tab: one group per state
                label("epic", r.browser), label("feature", r.suite),             // Behaviors tab: browser, then VM
                label("host", r.suite), label("thread", state));                 // Timeline tab: VM, then state
    }

    /** The Categories tab groups equal messages: failure label, then state, then the counties. */
    private static String groupMessage(TestResultJson r) {
        return r.category + (r.state == null ? "" : " (" + r.state + ")");
    }

    private static TestResult toAllure(TestResultJson r, FileSystemResultsWriter writer) {
        TestResult test = new TestResult()
                .setUuid(UUID.randomUUID().toString())
                .setHistoryId(r.suite + " " + r.name)
                .setFullName(r.suite + " " + r.name)
                .setName(displayName(r.name))
                .setLabels(labels(r))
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
                test.setStatusDetails(new StatusDetails().setMessage(groupMessage(r)).setTrace(line.details));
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

    /** Categories tab: one entry per failure label. Also used by the Cucumber hooks. */
    public static void writeCategories(Path output) throws IOException {
        List<Map<String, Object>> categories = new ArrayList<>();
        for (ListenersFailureCategory c : ListenersFailureCategory.values()) {
            Map<String, Object> category = new LinkedHashMap<>();
            category.put("name", c.label());
            category.put("matchedStatuses", Arrays.asList("failed"));
            category.put("messageRegex", Pattern.quote(c.label()) + ".*");
            categories.add(category);
        }
        new ObjectMapper().writeValue(output.resolve("categories.json").toFile(), categories);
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
