package naco.reusablecomponent;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.UnhandledAlertException;
import org.openqa.selenium.WebDriver;

/**
 * Second check of an unclear failure: opens the county website in a real browser and takes a screenshot.
 * This is a new visit, so it can differ from the REST answer; the title says what the browser got.
 * Used by the TestNG listener and the Cucumber hooks.
 */
public class BrowserCheck {

    /** Limit for opening a county website in the browser; the NACO pages keep the browser's own limit. */
    private static final Duration FAILED_WEBSITE_LIMIT = Duration.ofSeconds(30);

    /** For example "Opened in browser" or "Blocked in browser too (status 403)". */
    public final String title;
    /** The screenshot as a base64 data URI (JPEG). */
    public final String image;

    private BrowserCheck(String title, String image) {
        this.title = title;
        this.image = image;
    }

    /**
     * Opens the website and takes the screenshot; null when that is not possible.
     * The browser can be shared by parallel tests, so one website at a time (synchronized).
     */
    public static BrowserCheck open(WebDriver d, String website) {
        synchronized (d) {
            Duration normalLimit = null;
            try {
                normalLimit = d.manage().timeouts().getPageLoadTimeout();
                d.manage().timeouts().pageLoadTimeout(FAILED_WEBSITE_LIMIT);
                openBlankPage(d);
                try {
                    d.get(website);
                } catch (Exception pageError) {
                    // DNS / timeout error pages can still be captured
                }
                String title = browserAnswer(d);
                return new BrowserCheck(title, toJpegDataUri(((TakesScreenshot) d).getScreenshotAs(OutputType.BYTES)));
            } catch (Exception e) {
                System.err.println("Could not take failure screenshot: " + e.getMessage());
                return null;
            } finally {
                if (normalLimit != null) {
                    try {
                        d.manage().timeouts().pageLoadTimeout(normalLimit);
                    } catch (Exception e) {
                        System.err.println("Could not restore the page load limit: " + e.getMessage());
                    }
                }
            }
        }
    }

    /** The title and the screenshot as an HTML page with the image inside as base64 text; there is no image file. */
    public String toHtml() {
        return "<b>" + title + "</b><br><img src=\"" + image + "\" style=\"max-width:100%\">";
    }

    /** Clears the browser, so that the screenshot never shows the previous website when this one does not open. */
    private static void openBlankPage(WebDriver d) {
        try {
            d.get("about:blank");
        } catch (UnhandledAlertException signInWindow) {
            d.get("about:blank");   // the previous website left a sign-in window; it is closed now
        }
    }

    /** Status code the browser got for the open page, in words. */
    private static String browserAnswer(WebDriver d) {
        long status = 0;
        try {
            Object value = ((JavascriptExecutor) d).executeScript(
                    "var n = performance.getEntriesByType('navigation')[0]; return n && n.responseStatus || 0;");
            status = ((Number) value).longValue();
        } catch (UnhandledAlertException e) {
            return "Browser asks to sign in";
        } catch (Exception e) {
            // no answer, or an error page of the browser
        }
        if (status == 0) return "Did not open in browser";
        if (status == 200) return "Opened in browser";
        if (status == 403 || status == 429) return "Blocked in browser too (status " + status + ")";
        return "Browser got status " + status;
    }

    /** JPEG is several times smaller than PNG; with hundreds of embedded images the report would not open otherwise. */
    private static String toJpegDataUri(byte[] png) throws IOException {
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(png));
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);   // JPEG has no transparency
        rgb.createGraphics().drawImage(source, 0, 0, Color.WHITE, null);
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        ImageIO.write(rgb, "jpg", jpeg);
        return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(jpeg.toByteArray());
    }
}
