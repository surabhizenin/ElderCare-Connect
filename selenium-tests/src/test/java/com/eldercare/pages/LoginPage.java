package com.eldercare.pages;

import com.eldercare.utils.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** index.html - Login tab. */
public class LoginPage extends BasePage {
    private final By loginTab = By.id("showLoginBtn");
    private final By registerTab = By.id("showRegBtn");
    private final By loginForm = By.id("loginForm");
    private final By email = By.id("loginEmail");
    private final By password = By.id("loginPassword");
    private final By submit = By.cssSelector("#loginForm button[type='submit']");
    private final By errorBox = By.id("errorBox");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        driver.get(Config.baseUrl() + "/");
        visible(loginForm);
        return this;
    }

    public String title() {
        return driver.getTitle();
    }

    public boolean isLoginFormDisplayed() {
        return driver.findElement(loginForm).isDisplayed();
    }

    public DashboardPage loginAs(String userEmail, String userPassword) {
        submitCredentials(userEmail, userPassword);
        return new DashboardPage(driver).waitUntilLoaded();
    }

    public void submitCredentials(String userEmail, String userPassword) {
        click(loginTab);
        type(email, userEmail);
        type(password, userPassword);
        click(submit);
    }

    public String errorMessage() {
        return visible(errorBox).getText();
    }

    public RegisterPage goToRegister() {
        click(registerTab);
        return new RegisterPage(driver);
    }
}
