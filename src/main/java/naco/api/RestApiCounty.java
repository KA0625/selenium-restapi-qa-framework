package naco.api;


import static io.restassured.RestAssured.given;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.time.Instant;

import javax.net.ssl.SSLException;

import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.config.SSLConfig;
import io.restassured.response.Response;
import naco.reusablecomponent.ConfigReader;
public class RestApiCounty {
	
	    public static final int NO_RESPONSE = -1;   // DNS failure, connection refused, reset
	    public static final int TIMEOUT = -2;       // connect or read timeout
	    public static final int SSL_ERROR = -3;     // SSL / certificate failure

	    private static final String COUNTY_PATH = "/get/county";
	    private static final int MAX_REDIRECTS = 10;
	    private static final String USER_AGENT =
	            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";

	    // Set per request (not globally), so parallel threads never share RestAssured state.
	    private static final RestAssuredConfig CONFIG = RestAssuredConfig.config()
	            .httpClient(HttpClientConfig.httpClientConfig()
	                    .setParam("http.connection.timeout", 10000)        // connect timeout (ms)
	                    .setParam("http.socket.timeout", 20000)            // read timeout (ms)
	                    .setParam("http.connection-manager.timeout", 10000L))
	            .sslConfig(SSLConfig.sslConfig().relaxedHTTPSValidation());

	    private final String baseUrl;

	    public RestApiCounty() {
	        this.baseUrl = new ConfigReader().getBaseUrl();
	    }

	    /** Method 1: calls GET {baseUrl}/get/county?fips=... and returns the raw response. */
	    public Response getCounty(String fips) {
	        return given()
	                .config(CONFIG)
	                .baseUri(baseUrl)
	                .queryParam("fips", fips)
	                .header("accept", "application/json")
	                .header("User-Agent", USER_AGENT)
	                .when()
	                .get(COUNTY_PATH);
	    }

	    /** True when the response is HTTP 200 with a JSON body (so its fields can be read). */
	    public boolean isJson(Response response) {
	        String type = response.getContentType();
	        return response.statusCode() == 200 && type != null && type.toLowerCase().contains("json");
	    }

	    /** Reads "found" from the county JSON. */
	    public boolean isFound(Response response) {
	        Boolean found = response.jsonPath().get("found");
	        return Boolean.TRUE.equals(found);
	    }

	    /** Method 2: reads county.County_Website from the county JSON (no new API call). */
	    public String getWebsite(Response response) {
	        return response.jsonPath().getString("county.County_Website");
	    }

	 
	    public int getWebsiteStatus(String url) {
	        return checkWebsite(url).status;
	    }

	    /** Requests the website (a second time when no answer came) and keeps the details for the report. */
	    public WebsiteResult checkWebsite(String url) {
	        WebsiteResult result = new WebsiteResult();
	        result.link = withScheme(url);
	        for (int attempt = 1; attempt <= 2; attempt++) {
	            result.tries = attempt;
	            result.checkedAt = Instant.now();
	            try {
	                followRedirects(result);
	                result.responseMillis = Instant.now().toEpochMilli() - result.checkedAt.toEpochMilli();
	                return result;
	            } catch (Exception e) {
	                result.responseMillis = Instant.now().toEpochMilli() - result.checkedAt.toEpochMilli();
	                result.status = classify(e);
	                result.answer = describe(e);
	            }
	        }
	        return result;
	    }

	 
	    private void followRedirects(WebsiteResult result) throws Exception {
	        String current = result.link;
	        for (int hop = 0; hop < MAX_REDIRECTS; hop++) {
	            result.finalAddress = current;
	            Response response = given()
	                    .config(CONFIG)
	                    .urlEncodingEnabled(false)          // the link is already a URL; do not encode it again
	                    .header("User-Agent", USER_AGENT)
	                    .redirects().follow(false)
	                    .when()
	                    .get(current);
	            int status = response.statusCode();
	            result.status = status;
	            result.answer = response.statusLine().replaceFirst("^HTTP/\\S+\\s+", "").replace("<none>", "").trim();
	            String location = response.getHeader("Location");
	            if (status < 300 || status > 399 || location == null || location.isBlank()) {
	                return;
	            }
	            current = new URL(new URL(current), location.trim()).toString();   // relative or absolute
	        }
	        result.answer += " (stopped after " + MAX_REDIRECTS + " redirects)";
	    }

	  
	    public static String withScheme(String url) {
	        String link = url.trim();
	        if (!link.toLowerCase().startsWith("http://") && !link.toLowerCase().startsWith("https://")) {
	            link = "https://" + link;
	        }
	        return link;
	    }

	    /** The error in words, with the original message. */
	    private static String describe(Throwable e) {
	        for (Throwable t = e; t != null; t = t.getCause()) {
	            if (t instanceof UnknownHostException) return "No answer: address not found (DNS)";
	            if (t.getClass().getSimpleName().contains("ConnectTimeout")) return "No answer: no connection within 10 seconds";
	            if (t instanceof SocketTimeoutException) return "No answer: " + t.getMessage();
	            if (t.getCause() == null || t.getCause() == t) return "No answer: " + t.getClass().getSimpleName() + ": " + t.getMessage();
	        }
	        return "No answer";
	    }

	    private static int classify(Throwable e) {
	        for (Throwable t = e; t != null; t = t.getCause()) {
	            if (t instanceof SSLException) return SSL_ERROR;
	            if (t instanceof SocketTimeoutException
	                    || t.getClass().getSimpleName().contains("Timeout")) return TIMEOUT;
	            if (t instanceof UnknownHostException || t instanceof ConnectException
	                    || t instanceof NoRouteToHostException) return NO_RESPONSE;
	        }
	        return NO_RESPONSE;
	    }
	}


