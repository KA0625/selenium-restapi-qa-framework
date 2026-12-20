package naco.reusablecomponent.listeners;
import naco.api.RestApiCounty;

	
	public enum ListenersFailureCategory {

	    WEBSITE_DOWN("Website Down"),
	    TIMEOUT("Timeout"),
	    SSL_ERROR("SSL Error"),
	    BROKEN_LINK("Broken Link"),
	    BOTS_BLOCKED("Bots Blocked"),
	    CLIENT_ERROR("Client Error"),
	    SERVER_ERROR("Server Error (5xx)"),
	    NACO_INTEGRATION_ERROR("NACO Integration error"),
	    WEBSITE_LINK_ABSENT("Website link absent"),
	    TEST_FAILURE("Test Failure");     // a failure the test did not label (unexpected error)

	    /** Name of the TestNG result attribute that holds the category of a failed test. */
	    public static final String ATTRIBUTE = "FailureCategory";
	    /** Name of the TestNG result attribute that holds the county website that was checked. */
	    public static final String WEBSITE_ATTRIBUTE = "website";

	    private final String label;

	    ListenersFailureCategory(String label) {
	        this.label = label;
	    }

	    public String label() {
	        return label;
	    }

	    /** Category for a website status code that is not 200. */
	    public static ListenersFailureCategory fromStatus(int status) {
	        if (status == RestApiCounty.NO_RESPONSE) return WEBSITE_DOWN;
	        if (status == RestApiCounty.TIMEOUT) return TIMEOUT;
	        if (status == RestApiCounty.SSL_ERROR) return SSL_ERROR;
	        if (status == 404 || status == 410) return BROKEN_LINK;
	        if (status == 403 || status == 429) return BOTS_BLOCKED;
	        if (status >= 400 && status <= 499) return CLIENT_ERROR;
	        if (status >= 500 && status <= 599) return SERVER_ERROR;
	        return TEST_FAILURE;   // anything else that is not 200 (for example an unfollowed 3xx)
	    }
	}


