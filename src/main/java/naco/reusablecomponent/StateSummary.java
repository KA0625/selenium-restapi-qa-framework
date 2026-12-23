package naco.reusablecomponent;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import naco.reusablecomponent.listeners.ListenersFailureCategory;

/** The "State summary" table on the Extent dashboard. Used by the listener and by ReportMerger. */
public class StateSummary {

    /** One row of the table. */
    private static class StateRow {
        int pass, totalFail, skip;
        long firstStart = Long.MAX_VALUE, lastEnd;
        final Map<String, Integer> fails = new HashMap<>();   // category label -> count
    }

    private final Map<String, StateRow> rows = new TreeMap<>();

    /** Adds one test result. Results without a state are ignored. */
    public synchronized void add(TestResultJson result) {
        if (result.state == null) return;
        StateRow row = rows.computeIfAbsent(result.state, k -> new StateRow());
        if (result.status.equals("PASS")) row.pass++;
        else if (result.status.equals("SKIP")) row.skip++;
        else {
            row.totalFail++;
            row.fails.merge(result.category, 1, Integer::sum);
        }
        row.firstStart = Math.min(row.firstStart, result.startTime);
        row.lastEnd = Math.max(row.lastEnd, result.endTime);
    }

    public synchronized boolean isEmpty() {
        return rows.isEmpty();
    }

    /** Builds the table (State | each category | Fail | Pass | Skipped | Time) and the script that shows it. */
    public synchronized String script() {
        StringBuilder html = new StringBuilder();
        html.append("<div class='card' style='margin:15px'><div class='card-header'><h6 class='m-0'>State summary</h6></div>")
            .append("<div class='card-body p-0'><table class='table table-sm m-0'><thead><tr><th>State</th>");
        for (ListenersFailureCategory c : ListenersFailureCategory.values()) html.append("<th>").append(c.label()).append("</th>");
        html.append("<th>Fail</th><th>Pass</th><th>Skipped</th><th>Time taken</th></tr></thead><tbody>");

        for (Map.Entry<String, StateRow> e : rows.entrySet()) {
            StateRow r = e.getValue();
            html.append("<tr><td>").append(e.getKey()).append("</td>");
            for (ListenersFailureCategory c : ListenersFailureCategory.values()) html.append("<td>").append(r.fails.getOrDefault(c.label(), 0)).append("</td>");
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
