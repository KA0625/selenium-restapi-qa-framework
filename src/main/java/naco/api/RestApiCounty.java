package naco.api;


import static io.restassured.RestAssured.given;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;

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
	        String link = withScheme(url);
	        int result = NO_RESPONSE;
	        for (int attempt = 1; attempt <= 2; attempt++) {
	            try {
	                return followRedirects(link);
	            } catch (Exception e) {
	                result = classify(e);
	            }
	        }
	        return result;
	    }

	 
	    private int followRedirects(String link) throws Exception {
	        String current = link;
	        int status = NO_RESPONSE;
	        for (int hop = 0; hop < MAX_REDIRECTS; hop++) {
	            Response response = given()
	                    .config(CONFIG)
	                    .urlEncodingEnabled(false)          // the link is already a URL; do not encode it again
	                    .header("User-Agent", USER_AGENT)
	                    .redirects().follow(false)
	                    .when()
	                    .get(current);
	            status = response.statusCode();
	            String location = response.getHeader("Location");
	            if (status < 300 || status > 399 || location == null || location.isBlank()) {
	                return status;
	            }
	            current = new URL(new URL(current), location.trim()).toString();   // relative or absolute
	        }
	        return status;   
	    }

	  
	    public static String withScheme(String url) {
	        String link = url.trim();
	        if (!link.toLowerCase().startsWith("http://") && !link.toLowerCase().startsWith("https://")) {
	            link = "https://" + link;
	        }
	        return link;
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


