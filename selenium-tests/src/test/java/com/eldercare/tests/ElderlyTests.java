package com.eldercare.tests;

import com.eldercare.base.BaseTest;
import com.eldercare.pages.DashboardPage;
import com.eldercare.pages.LoginPage;
import com.eldercare.utils.ApiHelper;
import com.eldercare.utils.TestData;
import org.testng.Assert;
import org.testng.annotations.Test;

/** D. Elderly user functionality */
public class ElderlyTests extends BaseTest {

    @Test(description = "TC_ELD_01: Elderly user creates a request and it appears as Pending")
    public void createAssistanceRequest() {
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        DashboardPage dash = new LoginPage(driver).open().loginAs(elderly.email, elderly.password);

        String desc = TestData.uniqueText("Need help buying groceries");
        String alert = dash.submitAssistanceRequest("Grocery Assistance", desc, "12 MG Road, Mysuru",
                TestData.isoDatePlusDays(3));

        Assert.assertEquals(alert, "Request submitted!");
        Assert.assertTrue(dash.hasActiveRequest(desc), "New request should be listed");
        Assert.assertEquals(dash.statusOf(desc), "Pending");
    }

    @Test(description = "TC_ELD_02: A past preferred date is blocked in the browser and rejected by the server")
    public void pastDateIsRejected() {
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        DashboardPage dash = new LoginPage(driver).open().loginAs(elderly.email, elderly.password);

        // UI: the date picker has a min of today, so the browser refuses to submit
        String desc = TestData.uniqueText("Past date request");
        dash.fillAssistanceRequest("Household Assistance", desc, "Mysuru", TestData.isoDatePlusDays(-2));
        dash.clickSubmitRequest();
        Assert.assertFalse(dash.validationMessage("reqDate").isEmpty(), "Browser should flag the past date");
        Assert.assertFalse(dash.hasActiveRequest(desc), "Invalid request must not be created");

        // API: even if the browser check is bypassed, the server must reject it
        org.json.JSONObject body = new org.json.JSONObject()
                .put("category", "Household Assistance").put("description", desc)
                .put("location", "Mysuru").put("preferredDate", TestData.isoDatePlusDays(-2));
        java.net.http.HttpResponse<String> res = ApiHelper.send("POST", "/requests", body, elderly.token);
        Assert.assertEquals(res.statusCode(), 400, "Body: " + res.body());
        Assert.assertTrue(res.body().contains("Preferred date cannot be in the past"));
    }

    @Test(description = "TC_ELD_03: Elderly user cancels a Pending request")
    public void cancelPendingRequest() {
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        String desc = TestData.uniqueText("Request to cancel");
        ApiHelper.createRequest(elderly, "Medical Appointment", desc);

        DashboardPage dash = new LoginPage(driver).open().loginAs(elderly.email, elderly.password);
        Assert.assertTrue(dash.hasActiveRequest(desc));

        String alert = dash.clickOnRequest(desc, "Cancel Request");
        Assert.assertEquals(alert, "Request cancelled and deleted");
        Assert.assertTrue(dash.activeRequestGone(desc), "Cancelled request should disappear");
    }

    @Test(description = "TC_ELD_04: Status changes made by a volunteer are visible to the elderly user")
    public void statusUpdateVisibleToElderly() {
        ApiHelper.TestUser admin = ApiHelper.register("admin");
        ApiHelper.TestUser volunteer = ApiHelper.register("volunteer");
        ApiHelper.approveVolunteer(admin, volunteer);
        ApiHelper.TestUser elderly = ApiHelper.register("elderly");
        String desc = TestData.uniqueText("Track my request");
        String id = ApiHelper.createRequest(elderly, "Grocery Assistance", desc);
        ApiHelper.send("PATCH", "/requests/" + id + "/accept", null, volunteer.token);

        DashboardPage dash = new LoginPage(driver).open().loginAs(elderly.email, elderly.password);
        Assert.assertEquals(dash.statusOf(desc), "Accepted");
    }
}
