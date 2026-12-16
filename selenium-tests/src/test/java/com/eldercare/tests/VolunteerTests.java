package com.eldercare.tests;

import com.eldercare.base.BaseTest;
import com.eldercare.pages.DashboardPage;
import com.eldercare.pages.LoginPage;
import com.eldercare.utils.ApiHelper;
import com.eldercare.utils.TestData;
import org.testng.Assert;
import org.testng.annotations.Test;

/** C. Volunteer functionality */
public class VolunteerTests extends BaseTest {

    @Test(description = "TC_VOL_01: Unapproved volunteer cannot see requests")
    public void unapprovedVolunteerIsBlocked() {
        ApiHelper.TestUser volunteer = ApiHelper.register("volunteer");
        DashboardPage dash = new LoginPage(driver).open().loginAs(volunteer.email, volunteer.password);

        Assert.assertTrue(dash.bannerText().contains("(VOLUNTEER)"));
        Assert.assertTrue(dash.activeListText().contains("Account pending Admin approval"));
    }

    @Test(description = "TC_VOL_02: Approved volunteer sees open requests")
    public void approvedVolunteerSeesPendingRequests() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        ApiHelper.TestUser volunteer = ApiHelper.register("volunteer");
        ApiHelper.approveVolunteer(admin, volunteer);
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        String desc = TestData.uniqueText("Open request for volunteers");
        ApiHelper.createRequest(elderly, "Household Assistance", desc);

        DashboardPage dash = new LoginPage(driver).open().loginAs(volunteer.email, volunteer.password);
        Assert.assertEquals(dash.requestsHeading(), "Available & My Assigned Requests");
        Assert.assertTrue(dash.hasActiveRequest(desc), "Pending request should be visible to an approved volunteer");
    }

    @Test(description = "TC_VOL_03: Volunteer accepts a request and moves it to In Progress then Completed")
    public void acceptAndCompleteRequest() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        ApiHelper.TestUser volunteer = ApiHelper.register("volunteer");
        ApiHelper.approveVolunteer(admin, volunteer);
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        String desc = TestData.uniqueText("Medicine pickup");
        ApiHelper.createRequest(elderly, "Medical Appointment", desc);

        DashboardPage dash = new LoginPage(driver).open().loginAs(volunteer.email, volunteer.password);

        Assert.assertEquals(dash.clickOnRequest(desc, "Accept Request"), "Request accepted successfully");
        dash.waitForStatus(desc, "Accepted");

        Assert.assertEquals(dash.clickOnRequest(desc, "Mark In Progress"), "Status updated to In Progress");
        dash.waitForStatus(desc, "In Progress");

        Assert.assertEquals(dash.clickOnRequest(desc, "Mark Completed"), "Status updated to Completed");
        Assert.assertTrue(dash.isInHistory(desc), "Completed request should move to history");
    }
}
