package com.project.driver;

import com.project.config.ConfigManager;
import com.project.constants.Browser;
import com.project.utils.LoggerManager;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.safari.SafariDriver;

import java.time.Duration;
import java.util.Arrays;

/**
 * Factory responsible for creating fully-configured {@link WebDriver} instances.
 *
 * <p>Supports automatic driver management via WebDriverManager and manual driver paths.
 * Each invocation produces a brand-new driver; lifecycle management is handled by
 * {@link DriverManager}.</p>
 */
public final class DriverFactory {

    private static final ConfigManager CONFIG = ConfigManager.getInstance();

    private DriverFactory() {}

    /**
     * Create a WebDriver from the configured browser type.
     *
     * @return a fully-configured, ready-to-use WebDriver
     */
    public static WebDriver createDriver() {
        return createDriver(CONFIG.getBrowser());
    }

    /**
     * Create a WebDriver for an explicitly specified browser.
     *
     * @param browser the target browser
     * @return a fully-configured WebDriver
     */
    public static WebDriver createDriver(Browser browser) {
        LoggerManager.info("Creating WebDriver for browser: " + browser);

        WebDriver driver;
        boolean headless = CONFIG.isHeadless();

        switch (browser) {
            case CHROME:
            case CHROME_HEADLESS:
                driver = createChromeDriver(browser == Browser.CHROME_HEADLESS || headless);
                break;
            case FIREFOX:
            case FIREFOX_HEADLESS:
                driver = createFirefoxDriver(browser == Browser.FIREFOX_HEADLESS || headless);
                break;
            case EDGE:
            case EDGE_HEADLESS:
                driver = createEdgeDriver(browser == Browser.EDGE_HEADLESS || headless);
                break;
            case SAFARI:
                driver = createSafariDriver();
                break;
            default:
                throw new IllegalArgumentException("Unsupported browser: " + browser);
        }

        applyTimeouts(driver);
        LoggerManager.info("WebDriver created successfully for: " + browser);
        return driver;
    }

    // ------------------------------------------------------------------ //
    //  Browser-specific factories
    // ------------------------------------------------------------------ //

    private static WebDriver createChromeDriver(boolean headless) {
        if (CONFIG.useWebDriverManager()) {
            WebDriverManager.chromedriver().setup();
        }

        ChromeOptions options = new ChromeOptions();
        options.addArguments(
            "--no-sandbox",
            "--disable-dev-shm-usage",
            "--disable-extensions",
            "--remote-allow-origins=*",
            "--window-size=1920,1080",
            "--disable-blink-features=AutomationControlled",
            "--disable-infobars"
        );

        if (headless) {
            options.addArguments("--headless=new");
            LoggerManager.info("Chrome launched in headless mode");
        }

        // Suppress automation detection
        options.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);

        return new ChromeDriver(options);
    }

    private static WebDriver createFirefoxDriver(boolean headless) {
        if (CONFIG.useWebDriverManager()) {
            WebDriverManager.firefoxdriver().setup();
        }

        FirefoxOptions options = new FirefoxOptions();
        if (headless) {
            options.addArguments("--headless");
            LoggerManager.info("Firefox launched in headless mode");
        }
        return new FirefoxDriver(options);
    }

    private static WebDriver createEdgeDriver(boolean headless) {
        if (CONFIG.useWebDriverManager()) {
            WebDriverManager.edgedriver().setup();
        }

        EdgeOptions options = new EdgeOptions();
        if (headless) {
            options.addArguments("--headless=new");
            LoggerManager.info("Edge launched in headless mode");
        }
        return new EdgeDriver(options);
    }

    private static WebDriver createSafariDriver() {
        // Safari requires manual enabling of Remote Automation in Develop menu
        return new SafariDriver();
    }

    // ------------------------------------------------------------------ //
    //  Timeout configuration
    // ------------------------------------------------------------------ //

    private static void applyTimeouts(WebDriver driver) {
        driver.manage().timeouts()
            .implicitlyWait(Duration.ofSeconds(CONFIG.getImplicitWaitSeconds()))
            .pageLoadTimeout(Duration.ofSeconds(CONFIG.getPageLoadTimeoutSeconds()));
        driver.manage().window().maximize();
    }
}
