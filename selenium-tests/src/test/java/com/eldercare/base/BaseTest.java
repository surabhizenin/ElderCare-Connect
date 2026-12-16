package com.eldercare.base;

import com.eldercare.utils.Config;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.ITestContext;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;
import com.eldercare.listeners.ScreenshotListener;

import java.time.Duration;

/**
 * Starts a fresh Chrome for every test and closes it afterwards.
 * Selenium Manager (built into Selenium 4) downloads the matching ChromeDriver automatically.
 */
@Listeners(ScreenshotListener.class)
public abstract class BaseTest {
    protected WebDriver driver;

    @BeforeMethod(alwaysRun = true)
    public void startBrowser(ITestContext context) {
        ChromeOptions options = new ChromeOptions();
        if (Config.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--window-size=1366,900",
                "--disable-search-engine-choice-screen",
                // Prevent Chrome from crashing in constrained environments (no sandbox, limited /dev/shm)
                "--no-sandbox",
                "--disable-dev-shm-usage",
                // Let Chrome pick a free debugging port per session so parallel tests don't collide
                "--remote-debugging-port=0"
        );
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        // Make the driver available to the screenshot listener
        context.setAttribute("driver", driver);
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }
}
