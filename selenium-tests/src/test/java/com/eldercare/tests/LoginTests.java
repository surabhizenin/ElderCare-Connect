package com.eldercare.tests;

import com.eldercare.base.BaseTest;
import com.eldercare.pages.DashboardPage;
import com.eldercare.pages.LoginPage;
import com.eldercare.utils.ApiHelper;
import org.testng.Assert;
import org.testng.annotations.Test;

/** B. User login */
public class LoginTests extends BaseTest {

    @Test(groups = "smoke", description = "TC_LOG_01: Valid elderly credentials open the elderly dashboard")
    public void validLoginOpensDashboard() {
        ApiHelper.TestUser user = ApiHelper.register("elderly");
        DashboardPage dash = new LoginPage(driver).open().loginAs(user.email, user.password);

        Assert.assertTrue(dash.bannerText().contains("(ELDERLY)"));
        Assert.assertEquals(dash.requestsHeading(), "My Active Assistance Requests");
        Assert.assertEquals(dash.profileEmail(), user.email, "Profile card should load the user's email");
    }

    @Test(description = "TC_LOG_02: Wrong password shows an error and stays on the login page")
    public void wrongPasswordShowsError() {
        ApiHelper.TestUser user = ApiHelper.register("elderly");
        LoginPage login = new LoginPage(driver).open();
        login.submitCredentials(user.email, "WrongPass!");

        Assert.assertEquals(login.errorMessage(), "Invalid email or password");
        Assert.assertFalse(driver.getCurrentUrl().contains("dashboard"), "Should not reach the dashboard");
    }

    @Test(description = "TC_LOG_03: Unregistered email shows an error")
    public void unknownEmailShowsError() {
        LoginPage login = new LoginPage(driver).open();
        login.submitCredentials("nobody_" + System.currentTimeMillis() + "@eldercare-test.com", "Whatever1");

        Assert.assertEquals(login.errorMessage(), "Invalid email or password");
    }

    @Test(description = "TC_LOG_04: Each role sees the correct dashboard heading")
    public void roleBasedDashboards() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        DashboardPage dash = new LoginPage(driver).open().loginAs(admin.email, admin.password);
        Assert.assertTrue(dash.bannerText().contains("(ADMIN)"));
        Assert.assertEquals(dash.requestsHeading(), "All Platform Requests");
        Assert.assertTrue(dash.isAdminPanelVisible());
        Assert.assertFalse(dash.isElderlyFormVisible());
    }

    @Test(description = "TC_LOG_05: Logout returns to the login page and blocks the dashboard")
    public void logoutReturnsToLogin() {
        ApiHelper.TestUser user = ApiHelper.register("elderly");
        LoginPage login = new LoginPage(driver).open().loginAs(user.email, user.password).logout();

        Assert.assertTrue(login.isLoginFormDisplayed());
        driver.get(com.eldercare.utils.Config.baseUrl() + "/dashboard.html");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(5))
                .until(d -> d.getCurrentUrl().contains("index.html"));
        Assert.assertFalse(driver.getCurrentUrl().contains("dashboard"), "Dashboard should redirect when logged out");
    }
}
