package naco.api;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** This class shows what happened when a county website was requested. Shown in the report as the proof of a failed link check. */
public class WebsiteResult {

    /** How toHtml() begins; ReportMerger finds the details by it. */
    public static final String HTML_START = "<b>Response details</b>";

    /** The link that was requested. */
    public String link;
    /** The last address that was requested; differs from the link after redirects. */
    public String finalAddress;
    /** HTTP status code, or NO_RESPONSE, TIMEOUT or SSL_ERROR of RestApiCounty. */
    public int status;
    /** For example "404 Not Found", or the error when no answer came. */
    public String answer;
    /** Time of the last try. */
    public long responseMillis;
    public int tries;
    public Instant checkedAt;

    /** The details as an HTML table for the reports. */
    public String toHtml() {
        StringBuilder html = new StringBuilder(HTML_START + "<table class='table table-sm'>");
        row(html, "Link", link);
        if (!link.equals(finalAddress)) {
            row(html, "Redirected to", finalAddress);
        }
        row(html, "Response", answer);
        row(html, "Response time", responseMillis + " ms");
        row(html, "Tries", String.valueOf(tries));
        row(html, "Checked at", checkedAt.truncatedTo(ChronoUnit.SECONDS).toString().replace('T', ' ').replace("Z", " UTC"));
        return html.append("</table>").toString();
    }

    private static void row(StringBuilder html, String name, String value) {
        String text = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        html.append("<tr><td>").append(name).append("</td><td>").append(text).append("</td></tr>");
    }
}
