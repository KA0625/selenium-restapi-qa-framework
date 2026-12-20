package naco.hooks;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.Arrays;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.firefox.FirefoxDriver;

import io.cucumber.java.After;
import io.cucumber.java.AfterAll;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.github.bonigarcia.wdm.WebDriverManager;
import io.qameta.allure.Allure;
import naco.pageobject.Page1WelcomePage;
import naco.reusablecomponent.ConfigReader;

public class Hooks {

    private static WebDriver driver;

    /** County website checked in the current scenario (set by the step definition). */
    public String website;

    @Before
    public void resetScenario() {
        website = null;
    }

    @After
    public void screenshotOnFailure(Scenario scenario) {
        if (!scenario.isFailed()) {
            return;
        }
        try {
            if (website != null) {
                getDriver();                         // opens the browser if it is not open yet
                try {
                    driver.get(website);
                } catch (Exception navigationError) {
                    // error pages (DNS failure, timeout) can still be captured
                }
            } else if (driver == null) {
                return;                              // failed before any page or website (e.g. database)
            }
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Allure.addAttachment("Failed_Screenshot_" + scenario.getName(), "image/png",
                    new ByteArrayInputStream(screenshot), "png");
        } catch (Exception e) {
            System.err.println("Could not take screenshot: " + e.getMessage());
        }
    }

    @AfterAll
    public static void closeBrowser() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    /** Opens the NACO explorer home page and returns its page object. */
    public Page1WelcomePage openExplorer() {
        getDriver().get(new ConfigReader().getBaseUrl());
        return new Page1WelcomePage(driver);
    }

    /** The browser, opened on first use. */
    public static WebDriver getDriver() {
        if (driver == null) {
            driver = initializeDriver(new ConfigReader().getBrowser());
            driver.manage().window().maximize();
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        }
        return driver;
    }

    private static WebDriver initializeDriver(String browserName) {
        if (browserName.equalsIgnoreCase("chrome")) {
            WebDriverManager.chromedriver().setup();
            ChromeOptions options = new ChromeOptions();
            options.setAcceptInsecureCerts(true);
            options.addArguments("--ignore-certificate-errors");
            options.addArguments("--allow-insecure-localhost");
            options.setExperimentalOption("excludeSwitches", Arrays.asList("enable-logging", "enable-automation"));
            options.setExperimentalOption("useAutomationExtension", false);
            return new ChromeDriver(options);
        } else if (browserName.equalsIgnoreCase("firefox")) {
            WebDriverManager.firefoxdriver().setup();
            return new FirefoxDriver();
        } else if (browserName.equalsIgnoreCase("edge")) {
            // Selenium Manager uses the cached msedgedriver. WebDriverManager 5.7.0
            // still downloads from msedgedriver.azureedge.net, which no longer resolves.
            return new EdgeDriver();
        }
        throw new RuntimeException("Invalid browser name in global.properties: " + browserName);
    }
}
