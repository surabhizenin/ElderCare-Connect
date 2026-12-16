package com.eldercare.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/** dashboard.html - shared by all three roles; sections are shown/hidden by role. */
public class DashboardPage extends BasePage {
    private final By banner = By.id("userBanner");
    private final By logoutBtn = By.xpath("//header//button[normalize-space()='Logout']");
    private final By profileEmail = By.id("profEmail");

    // Elderly
    private final By elderlyCard = By.id("elderlyFormCard");
    private final By category = By.id("reqCategory");
    private final By description = By.id("reqDescription");
    private final By location = By.id("reqLocation");
    private final By date = By.id("reqDate");
    private final By submitRequest = By.cssSelector("#requestForm button[type='submit']");

    // Shared lists
    private final By requestsHeading = By.id("requestsHeading");
    private final By activeList = By.id("activeRequestsList");
    private final By historyList = By.id("historyRequestsList");

    // Admin
    private final By adminCard = By.id("adminCard");
    private final By usersList = By.id("usersList");

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public DashboardPage waitUntilLoaded() {
        wait.until(ExpectedConditions.urlContains("dashboard.html"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(banner, "Logged in as"));
        // wait for the requests list to finish its first fetch
        wait.until(d -> !d.findElement(activeList).getText().trim().equals("Loading..."));
        return this;
    }

    public String bannerText() {
        return visible(banner).getText();
    }

    public String requestsHeading() {
        return visible(requestsHeading).getText();
    }

    public String profileEmail() {
        wait.until(d -> !d.findElement(profileEmail).getText().equals("Loading..."));
        return driver.findElement(profileEmail).getText();
    }

    public boolean isElderlyFormVisible() {
        return driver.findElement(elderlyCard).isDisplayed();
    }

    public boolean isAdminPanelVisible() {
        return driver.findElement(adminCard).isDisplayed();
    }

    public String activeListText() {
        return visible(activeList).getText();
    }

    public LoginPage logout() {
        click(logoutBtn);
        return new LoginPage(driver);
    }

    // ---------- Elderly actions ----------

    /** Fills the request form without submitting it. */
    public void fillAssistanceRequest(String categoryValue, String desc, String loc, String isoDate) {
        new Select(visible(category)).selectByValue(categoryValue);
        type(description, desc);
        type(location, loc);
        // Date inputs depend on the OS locale when typing, so set the ISO value directly.
        WebElement dateEl = visible(date);
        ((JavascriptExecutor) driver).executeScript("arguments[0].value = arguments[1];", dateEl, isoDate);
        pause();
    }

    public void clickSubmitRequest() {
        click(submitRequest);
    }

    /** Fills and submits the request form; returns the alert message shown by the app. */
    public String submitAssistanceRequest(String categoryValue, String desc, String loc, String isoDate) {
        fillAssistanceRequest(categoryValue, desc, loc, isoDate);
        clickSubmitRequest();
        return acceptAlert();
    }

    /** Browser (HTML5) validation message for a field, e.g. a past date below the min. */
    public String validationMessage(String fieldId) {
        return driver.findElement(By.id(fieldId)).getAttribute("validationMessage");
    }

    // ---------- Request cards (looked up by their unique description text) ----------

    private By activeCard(String desc) {
        return By.xpath("//div[@id='activeRequestsList']//div[contains(@class,'request-item')][contains(., '" + desc + "')]");
    }

    private By historyCard(String desc) {
        return By.xpath("//div[@id='historyRequestsList']//div[contains(@class,'request-item')][contains(., '" + desc + "')]");
    }

    public boolean hasActiveRequest(String desc) {
        try {
            visible(activeCard(desc));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean activeRequestGone(String desc) {
        try {
            wait.until(ExpectedConditions.invisibilityOfElementLocated(activeCard(desc)));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String statusOf(String desc) {
        return visible(activeCard(desc)).findElement(By.cssSelector(".badge")).getText();
    }

    public void waitForStatus(String desc, String status) {
        // Use a longer timeout here — the list re-fetches after each volunteer action
        // and the badge may not update within the standard 10-second window.
        WebDriverWait longWait = new WebDriverWait(driver, java.time.Duration.ofSeconds(20));
        longWait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.xpath("//div[@id='activeRequestsList']//div[contains(@class,'request-item')][contains(., '"
                        + desc + "')]//span[contains(@class,'badge')]"), status));
    }

    /** Clicks a button (e.g. "Accept Request") inside a request card and returns the alert text. */
    public String clickOnRequest(String desc, String buttonText) {
        By button = By.xpath("//div[@id='activeRequestsList']//div[contains(@class,'request-item')][contains(., '"
                + desc + "')]//button[normalize-space()='" + buttonText + "']");
        click(button);
        String alertText = acceptAlert();
        // After an action the app re-fetches the list; wait for it to finish before the caller asserts a badge.
        wait.until(d -> {
            String t = d.findElement(activeList).getText().trim();
            return !t.equals("Loading...") && !t.isEmpty();
        });
        return alertText;
    }

    public boolean isInHistory(String desc) {
        try {
            visible(historyCard(desc));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Admin actions ----------

    private By userRow(String email) {
        return By.xpath("//div[@id='usersList']/div[contains(@class,'request-item')][contains(., '" + email + "')]");
    }

    public boolean adminSeesUser(String email) {
        wait.until(d -> !d.findElement(usersList).getText().startsWith("Loading"));
        try {
            visible(userRow(email));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String approveVolunteer(String email) {
        adminSeesUser(email);
        WebElement row = visible(userRow(email));
        WebElement approve = row.findElement(By.xpath(".//button[contains(.,'Verify & Approve Volunteer')]"));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", approve);
        approve.click();
        return acceptAlert();
    }

    public boolean userShowsVerified(String email) {
        By badge = By.xpath("//div[@id='usersList']/div[contains(@class,'request-item')][contains(., '"
                + email + "')]//span[contains(@class,'badge') and normalize-space()='Verified']");
        try {
            visible(badge);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
