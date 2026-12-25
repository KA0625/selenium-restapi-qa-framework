package naco.hooks;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Arrays;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.firefox.FirefoxDriver;

import io.cucumber.java.AfterAll;
import io.github.bonigarcia.wdm.WebDriverManager;
import naco.pageobject.Page1WelcomePage;
import naco.reusablecomponent.ConfigReader;
import naco.reusablecomponent.ReportMerger;

public class Hooks {

    private static WebDriver driver;

    /** Failure labels for the Categories tab. */
    @AfterAll
    public static void writeCategories() throws IOException {
        ReportMerger.writeCategories(Paths.get("allure-results"));
    }

    @AfterAll
    public static void closeBrowser() {
        if (driver != null) {
            try {
                driver.quit();
            } catch (WebDriverException e) {
                System.err.println("Could not close the browser: " + e.getMessage());   // it was already dead
            }
            driver = null;
        }
    }

    /** Opens the NACO explorer home page and returns its page object. */
    public Page1WelcomePage openExplorer() {
        getDriver().get(new ConfigReader().getBaseUrl());
        return new Page1WelcomePage(driver);
    }

    /** The browser, opened on first use, and again when it crashed or was closed. */
    public static WebDriver getDriver() {
        if (driver != null && !isAlive()) {
            System.out.println("The browser is gone; opening a new one.");
            closeBrowser();
        }
        if (driver == null) {
            driver = initializeDriver(new ConfigReader().getBrowser());
            try {
                driver.manage().window().maximize();
            } catch (WebDriverException e) {
                driver.manage().window().setSize(new Dimension(1920, 1080));   // the virtual screen of a cloud VM cannot maximize
            }
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        }
        return driver;
    }

    private static boolean isAlive() {
        try {
            driver.getWindowHandle();
            return true;
        } catch (WebDriverException e) {
            return false;
        }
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
