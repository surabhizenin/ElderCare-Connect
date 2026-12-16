package com.eldercare.tests;

import com.eldercare.base.BaseTest;
import com.eldercare.pages.DashboardPage;
import com.eldercare.pages.LoginPage;
import com.eldercare.utils.ApiHelper;
import com.eldercare.utils.TestData;
import org.testng.Assert;
import org.testng.annotations.Test;

/** E. Administrator functionality */
public class AdminTests extends BaseTest {

    @Test(description = "TC_ADM_01: Admin sees the admin panel and the list of users")
    public void adminPanelLoadsUsers() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");

        DashboardPage dash = new LoginPage(driver).open().loginAs(admin.email, admin.password);
        Assert.assertTrue(dash.isAdminPanelVisible());
        Assert.assertTrue(dash.adminSeesUser(elderly.email), "Admin should see newly registered users");
    }

    @Test(description = "TC_ADM_02: Admin approves a pending volunteer")
    public void adminApprovesVolunteer() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        ApiHelper.TestUser volunteer = ApiHelper.register("volunteer");

        DashboardPage dash = new LoginPage(driver).open().loginAs(admin.email, admin.password);
        String alert = dash.approveVolunteer(volunteer.email);

        Assert.assertEquals(alert, volunteer.name + " has been verified");
        Assert.assertTrue(dash.userShowsVerified(volunteer.email), "Volunteer should now show as Verified");
    }

    @Test(description = "TC_ADM_03: Admin can see requests from all users")
    public void adminSeesAllRequests() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        String desc = TestData.uniqueText("Visible to admin");
        ApiHelper.createRequest(elderly, "Grocery Assistance", desc);

        DashboardPage dash = new LoginPage(driver).open().loginAs(admin.email, admin.password);
        Assert.assertEquals(dash.requestsHeading(), "All Platform Requests");
        Assert.assertTrue(dash.hasActiveRequest(desc));
    }
}
