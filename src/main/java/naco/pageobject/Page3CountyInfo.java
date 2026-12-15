package naco.pageobject;

import static io.restassured.RestAssured.given;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.*;

import org.openqa.selenium.WebDriver;

import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.devtools.SeleniumCdpConnection;
import org.openqa.selenium.devtools.v147.v147Domains;
import org.openqa.selenium.devtools.v147.network.Network;
import org.openqa.selenium.devtools.v147.network.model.ResourceType;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.Augmenter;
import org.openqa.selenium.devtools.Connection;


import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import naco.reusablecomponent.AbstractComponents;
import naco.reusablecomponent.ConfigReader;

public class Page3CountyInfo extends AbstractComponents {

    public WebDriver driver;
    private static final AtomicBoolean CDP_WARNING_SHOWN = new AtomicBoolean(false);
    private final String linkCheck = new ConfigReader().getLinkCheck();

    public Page3CountyInfo(WebDriver driver) {
        super(driver);
        this.driver = driver;
        PageFactory.initElements(driver, this);
    }

    // Extract county website links from API
    public Map<String, String> getCountyInfo(Map<String, String> countyData) {
        RestAssured.useRelaxedHTTPSValidation();
        Map<String, String> countywebsite = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : countyData.entrySet()) {

            String countyName = entry.getKey();
            String fips = entry.getValue();

            RestAssured.baseURI = "https://explorer.naco.org";

            String response = given()
                    .relaxedHTTPSValidation()
                    .queryParam("fips", fips)
                    .header("accept", "application/json")
                    .header("User-Agent", "Mozilla/5.0")
                    .when()
                    .get("/get/county")
                    .then()
                    .assertThat().statusCode(200).and().contentType(ContentType.JSON)
                    .extract().asString();

            JsonPath js = new JsonPath(response);
            String websitelink = js.get("county.County_Website");
            countywebsite.put(countyName, websitelink);
        }
        return countywebsite;
    }

    // Simple RestAssured GET status
    public int getLinkStatusCode(String link) {
        try {
            return RestAssured.given().header("User-Agent", "Mozilla/5.0")
                    .when().get(link).then().extract().statusCode();
        } catch (Exception e) {
            return -1;
        }
    }

    // Robust HTTP probe fallback
    public int getHttpStatusFallback(String urlString) {
        HttpURLConnection connection = null;
        try {
            if (urlString == null || urlString.trim().isEmpty()) return -1;
            if (!urlString.startsWith("http://") && !urlString.startsWith("https://")) {
                urlString = "https://" + urlString;
            }
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setInstanceFollowRedirects(true);

            connection.connect();
            return connection.getResponseCode();
        } catch (java.net.UnknownHostException uhe) {
            return 503;
        } catch (java.net.ConnectException ce) {
            return 503;
        } catch (java.net.SocketTimeoutException ste) {
            return 408;
        } catch (Exception e) {
            return -1;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

   // Classify WebDriverException
    public int classifyWebDriverException(WebDriverException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        Throwable cause = e.getCause();

       
        if (msg.contains("err_name_not_resolved") || cause instanceof java.net.UnknownHostException) return 503;
        if (msg.contains("err_connection_refused") || cause instanceof java.net.ConnectException) return 503;
        if (msg.contains("ssl") || cause instanceof javax.net.ssl.SSLHandshakeException) return 525;
       
        if (msg.contains("err_connection_timed_out") || msg.contains("err_timed_out") || e instanceof org.openqa.selenium.TimeoutException || msg.contains("timed out")) return 408;


        return 520;
    }

    // CDP status capture
    public int getStatusCDP(String link) {
        if (link == null || link.trim().isEmpty()) return -1;
        if (!link.startsWith("http://") && !link.startsWith("https://")) {
            link = "https://" + link;
        }

        DevTools devTools;
        AtomicInteger status = new AtomicInteger(-1);
        AtomicReference<String> mainFrame = new AtomicReference<>();
        try {
           
            Optional<Connection> connection = SeleniumCdpConnection.create(driver);
            if (connection.isEmpty()) {          // not a Chromium browser -> no CDP
                return getStatusHybrid(link);
            }
            devTools = new DevTools(v147Domains::new, connection.get());
            devTools.createSessionIfThereIsNotOne();
            devTools.send(Network.enable(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()));
            devTools.addListener(Network.responseReceived(), event -> {
                // Keep the LAST response of the main frame, so a redirect (301/302) ends as the
                // status the browser finally received. Iframe documents are ignored.
                if (event.getType() == ResourceType.DOCUMENT && event.getResponse() != null) {
                    String frame = String.valueOf(event.getFrameId().orElse(null));
                    mainFrame.compareAndSet(null, frame);
                    if (frame.equals(mainFrame.get())) {
                        status.set(event.getResponse().getStatus());
                    }
                }
            });
        } catch (Exception e) {
           
            if (CDP_WARNING_SHOWN.compareAndSet(false, true)) {
                System.err.println("CDP unavailable, using REST/HTTP check instead: " + e.getMessage());
            }
            return getStatusHybrid(link);
        }

        try {
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(45));
            driver.get(link);
        } catch (WebDriverException e) {
            int classified = classifyWebDriverException(e);
            if (classified != 520) return classified;
            int probe = getHttpStatusFallback(link);
            return probe > 0 && probe != 200 ? probe : 520;
        } finally {
            try {
                devTools.clearListeners();
                devTools.send(Network.disable());
                devTools.close();
            } catch (Exception ignored) {
                // session may already be closed
            }
        }
        return status.get() > 0 ? status.get() : getHttpStatusFallback(link);
    }

    /** Link check used by the tests: CDP when linkCheck=cdp, otherwise REST Assured with HTTP fallback. */
    public int getLinkStatus(String url) {
        return "cdp".equalsIgnoreCase(linkCheck) ? getStatusCDP(url) : getStatusHybrid(url);
    }

    public int getStatusHybrid(String url) {

        // 1. Try RestAssured GET first (fast + works on Grid)
        int restStatus = getLinkStatusCode(url);
        if (restStatus > 0) {
            return restStatus;
        }

        // 2. Fallback to HTTP probe (works everywhere)
        return getHttpStatusFallback(url);
    }
}
