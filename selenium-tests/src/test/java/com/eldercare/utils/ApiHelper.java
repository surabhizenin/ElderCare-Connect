package com.eldercare.utils;

import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Calls the REST API directly to ARRANGE test data quickly (create users, approve volunteers,
 * create requests). The behaviour under test is then exercised and ASSERTED through the browser.
 */
public final class ApiHelper {
    private ApiHelper() {}

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    /** Simple holder for a registered user. */
    public static class TestUser {
        public final String id, name, email, password, role, token;

        TestUser(String id, String name, String email, String password, String role, String token) {
            this.id = id; this.name = name; this.email = email;
            this.password = password; this.role = role; this.token = token;
        }
    }

    public static HttpResponse<String> send(String method, String path, JSONObject body, String token) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(Config.apiUrl() + path))
                    .header("Content-Type", "application/json")
                    .method(method, body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body.toString()));
            if (token != null) b.header("Authorization", "Bearer " + token);
            return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new RuntimeException("API call failed: " + method + " " + path + " -> " + e.getMessage(), e);
        }
    }

    public static TestUser register(String role) {
        String name = "Test " + Character.toUpperCase(role.charAt(0)) + role.substring(1);
        String email = TestData.uniqueEmail(role);
        JSONObject body = new JSONObject()
                .put("name", name)
                .put("email", email)
                .put("password", TestData.PASSWORD)
                .put("phone", "9876543210")
                .put("address", "12 MG Road, Mysuru")
                .put("role", role);
        if (role.equals("volunteer")) {
            body.put("idProofNumber", "XXXX-XXXX-1234").put("volunteerBio", "Automation test volunteer");
        }
        HttpResponse<String> res = send("POST", "/auth/register", body, null);
        if (res.statusCode() != 201) {
            throw new IllegalStateException("Could not register " + role + ": " + res.statusCode() + " " + res.body());
        }
        JSONObject json = new JSONObject(res.body());
        return new TestUser(json.getJSONObject("user").getString("id"), name, email,
                TestData.PASSWORD, role, json.getString("token"));
    }

    public static void approveVolunteer(TestUser admin, TestUser volunteer) {
        HttpResponse<String> res = send("PATCH", "/admin/verify/" + volunteer.id, null, admin.token);
        if (res.statusCode() != 200) {
            throw new IllegalStateException("Could not approve volunteer: " + res.body());
        }
    }

    /** Creates an assistance request as an elderly user and returns its id. */
    public static String createRequest(TestUser elderly, String category, String description) {
        JSONObject body = new JSONObject()
                .put("category", category)
                .put("description", description)
                .put("location", "12 MG Road, Mysuru")
                .put("preferredDate", TestData.isoDatePlusDays(2));
        HttpResponse<String> res = send("POST", "/requests", body, elderly.token);
        if (res.statusCode() != 201) {
            throw new IllegalStateException("Could not create request: " + res.body());
        }
        return new JSONObject(res.body()).getJSONObject("request").getString("_id");
    }
}
