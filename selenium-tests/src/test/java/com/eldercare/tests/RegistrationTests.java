package com.eldercare.tests;

import com.eldercare.base.BaseTest;
import com.eldercare.pages.DashboardPage;
import com.eldercare.pages.LoginPage;
import com.eldercare.pages.RegisterPage;
import com.eldercare.utils.ApiHelper;
import com.eldercare.utils.TestData;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.net.http.HttpResponse;

/** A. User registration */
public class RegistrationTests extends BaseTest {

    @Test(description = "TC_REG_01: Elderly user registers with valid details and lands on the dashboard")
    public void registerElderlyWithValidDetails() {
        String email = TestData.uniqueEmail("elderly");
        RegisterPage reg = new LoginPage(driver).open().goToRegister();
        DashboardPage dash = reg.fill("Ramesh Rao", email, TestData.PASSWORD, "9876543210", "12 MG Road, Mysuru", "elderly")
                .submitExpectingSuccess();

        Assert.assertTrue(dash.bannerText().contains("Ramesh Rao"), "Banner should show the user's name");
        Assert.assertTrue(dash.bannerText().contains("(ELDERLY)"), "Banner should show the ELDERLY role");
        Assert.assertTrue(dash.isElderlyFormVisible(), "Elderly user should see the request form");
    }

    @Test(description = "TC_REG_02: Selecting Volunteer reveals ID proof and background fields")
    public void volunteerFieldsAppearForVolunteerRole() {
        RegisterPage reg = new LoginPage(driver).open().goToRegister();
        Assert.assertFalse(reg.volunteerFieldsVisible(), "Volunteer fields hidden by default");
        reg.fill("Asha Volunteer", TestData.uniqueEmail("volunteer"), TestData.PASSWORD, "9876543210", "Mysuru", "volunteer");
        Assert.assertTrue(reg.volunteerFieldsVisible(), "Volunteer fields should appear for the Volunteer role");
    }

    @Test(description = "TC_REG_03: Volunteer registers and is told the account is pending admin approval")
    public void registerVolunteerIsPendingApproval() {
        RegisterPage reg = new LoginPage(driver).open().goToRegister();
        DashboardPage dash = reg.fill("Asha Volunteer", TestData.uniqueEmail("volunteer"), TestData.PASSWORD,
                        "9876543210", "Mysuru", "volunteer")
                .fillVolunteerDetails("XXXX-XXXX-1234", "Engineering student, community service")
                .submitExpectingSuccess();

        Assert.assertTrue(dash.bannerText().contains("(VOLUNTEER)"));
        Assert.assertTrue(dash.activeListText().contains("pending Admin approval"),
                "Unapproved volunteer should see the pending approval message");
    }

    @Test(description = "TC_REG_04: Registering with an email that already exists shows an error")
    public void duplicateEmailIsRejected() {
        ApiHelper.TestUser existing = ApiHelper.register("elderly");
        RegisterPage reg = new LoginPage(driver).open().goToRegister();
        reg.fill("Duplicate User", existing.email, TestData.PASSWORD, "9876543210", "Mysuru", "elderly").submit();

        Assert.assertEquals(reg.errorMessage(), "User already exists with this email");
        Assert.assertTrue(reg.isStillOnRegisterForm());
    }

    @Test(description = "TC_REG_05: Password shorter than 6 characters is blocked by the form")
    public void shortPasswordIsBlocked() {
        RegisterPage reg = new LoginPage(driver).open().goToRegister();
        reg.fill("Short Pwd", TestData.uniqueEmail("elderly"), "abc", "9876543210", "Mysuru", "elderly").submit();

        Assert.assertTrue(reg.isStillOnRegisterForm(), "Form must not submit");
        Assert.assertFalse(reg.validationMessage("regPassword").isEmpty(), "Browser should flag the password field");
    }

    @Test(description = "TC_REG_06: Volunteer without ID proof / background cannot submit")
    public void volunteerWithoutIdIsBlocked() {
        RegisterPage reg = new LoginPage(driver).open().goToRegister();
        reg.fill("No ID Volunteer", TestData.uniqueEmail("volunteer"), TestData.PASSWORD, "9876543210", "Mysuru", "volunteer")
                .submit();

        Assert.assertTrue(reg.isStillOnRegisterForm(), "Form must not submit");
        Assert.assertFalse(reg.validationMessage("idProofNumber").isEmpty(), "ID proof should be required");
    }

    @Test(description = "TC_REG_07: Backend rejects an invalid email even if the browser check is bypassed")
    public void backendRejectsInvalidEmail() {
        JSONObject body = new JSONObject()
                .put("name", "Bad Email").put("email", "not-an-email").put("password", TestData.PASSWORD)
                .put("phone", "9876543210").put("address", "Mysuru").put("role", "elderly");
        HttpResponse<String> res = ApiHelper.send("POST", "/auth/register", body, null);

        Assert.assertEquals(res.statusCode(), 400, "Server-side validation should reject it. Body: " + res.body());
        Assert.assertEquals(new JSONObject(res.body()).getString("message"), "Valid email is required");
    }
}
