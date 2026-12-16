package com.eldercare.tests;

import com.eldercare.base.BaseTest;
import com.eldercare.pages.LoginPage;
import com.eldercare.utils.ApiHelper;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.net.http.HttpResponse;

/** Quick checks that a fresh deployment is alive. Run with: mvn test -DsuiteXml=smoke.xml -DbaseUrl=http://VM-IP:5000 */
public class SmokeTests extends BaseTest {

    @Test(groups = "smoke", description = "Health endpoint reports the API and MongoDB as UP")
    public void healthEndpointIsUp() {
        HttpResponse<String> res = ApiHelper.send("GET", "/health", null, null);
        Assert.assertEquals(res.statusCode(), 200, "Health check HTTP status. Body: " + res.body());
        JSONObject json = new JSONObject(res.body());
        Assert.assertEquals(json.getString("status"), "UP");
        Assert.assertEquals(json.getString("database"), "connected");
    }

    @Test(groups = "smoke", description = "Home page loads with the correct title and login form")
    public void homePageLoads() {
        LoginPage login = new LoginPage(driver).open();
        Assert.assertEquals(login.title(), "ElderCare Connect - Login & Register");
        Assert.assertTrue(login.isLoginFormDisplayed(), "Login form should be visible");
    }
}
