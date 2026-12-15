package naco.reusablecomponent;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class ConfigReader {
    private Properties prop;

    public ConfigReader() {
        prop = new Properties();
        try {
            FileInputStream fis = new FileInputStream(
                    System.getProperty("user.dir") + "/src/test/resources/global.properties");
            prop.load(fis);
        } catch (IOException e) {
            System.err.println("Could not load global.properties, using defaults.");
        }
    }

    public String getBaseUrl() {
        String env = System.getenv("BASE_URL");
        String sys = System.getProperty("baseUrl");
        return env != null ? env : (sys != null ? sys : prop.getProperty("baseUrl"));
    }

    public String getBrowser() {
        String env = System.getenv("BROWSER");
        String sys = System.getProperty("browser");
        return env != null ? env : (sys != null ? sys : prop.getProperty("browser", "chrome"));
    }

    public boolean getRunOnGrid() {
        String env = System.getenv("RUN_ON_GRID");
        String sys = System.getProperty("runOnGrid");
        return env != null ? Boolean.parseBoolean(env)
                : (sys != null ? Boolean.parseBoolean(sys)
                : Boolean.parseBoolean(prop.getProperty("runOnGrid", "true")));
    }
    
    public String getBrowserVersion() {
    	       String env = System.getenv("BROWSER_VERSION");
    	        String sys = System.getProperty("browserVersion");
    	        String v = env != null ? env : (sys != null ? sys : prop.getProperty("browserVersion"));
    	        return (v == null || v.trim().isEmpty()) ? null : v.trim();
    	    }
    	
    	   
    	    public String getLinkCheck() {
    	        String env = System.getenv("LINK_CHECK");
    	        String sys = System.getProperty("linkCheck");
    	        return env != null ? env : (sys != null ? sys : prop.getProperty("linkCheck", "hybrid"));
    	    }
    	

    
    public String getDbUrl() {
        String env = System.getenv("DB_URL");
        String sys = System.getProperty("dbUrl");
        return env != null ? env : (sys != null ? sys : prop.getProperty("dbUrl"));
    }

    public String getDbUser() {
        String env = System.getenv("DB_USER");
        String sys = System.getProperty("dbUser");
        return env != null ? env : (sys != null ? sys : prop.getProperty("dbUser"));
    }

    public String getDbPassword() {
        String env = System.getenv("DB_PASSWORD");
        String sys = System.getProperty("dbPassword");
        return env != null ? env : (sys != null ? sys : prop.getProperty("dbPassword"));
    }
}
