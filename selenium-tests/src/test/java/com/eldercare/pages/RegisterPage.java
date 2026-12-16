package com.eldercare.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/** index.html - Register tab. */
public class RegisterPage extends BasePage {
    private final By form = By.id("registerForm");
    private final By name = By.id("regName");
    private final By email = By.id("regEmail");
    private final By password = By.id("regPassword");
    private final By phone = By.id("regPhone");
    private final By address = By.id("regAddress");
    private final By role = By.id("regRole");
    private final By idProof = By.id("idProofNumber");
    private final By bio = By.id("volunteerBio");
    private final By submit = By.cssSelector("#registerForm button[type='submit']");
    private final By errorBox = By.id("errorBox");

    public RegisterPage(WebDriver driver) {
        super(driver);
        visible(form);
    }

    public RegisterPage fill(String fullName, String mail, String pwd, String phoneNo, String addr, String roleValue) {
        type(name, fullName);
        type(email, mail);
        type(password, pwd);
        type(phone, phoneNo);
        type(address, addr);
        new Select(visible(role)).selectByValue(roleValue);
        pause();
        return this;
    }

    public RegisterPage fillVolunteerDetails(String idNumber, String background) {
        type(idProof, idNumber);
        type(bio, background);
        return this;
    }

    public boolean volunteerFieldsVisible() {
        return driver.findElement(idProof).isDisplayed();
    }

    public void submit() {
        click(submit);
    }

    public DashboardPage submitExpectingSuccess() {
        submit();
        return new DashboardPage(driver).waitUntilLoaded();
    }

    public String errorMessage() {
        return visible(errorBox).getText();
    }

    /** Browser (HTML5) validation message for a field, e.g. when minlength or required fails. */
    public String validationMessage(String fieldId) {
        WebElement el = driver.findElement(By.id(fieldId));
        return el.getAttribute("validationMessage");
    }

    public boolean isStillOnRegisterForm() {
        return driver.getCurrentUrl().matches(".*/(index\\.html)?$") && driver.findElement(form).isDisplayed();
    }
}
