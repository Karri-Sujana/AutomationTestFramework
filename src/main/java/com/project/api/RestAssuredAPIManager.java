package com.project.api;

import com.project.config.ConfigManager;
import com.project.utils.LoggerManager;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Fluent REST API testing manager built on RestAssured.
 *
 * <p>Provides a builder-pattern interface for constructing and executing
 * HTTP requests, then exposes the raw {@link Response} for assertion.</p>
 *
 * <p>Usage:</p>
 * <pre>
 *   Response response = new RestAssuredAPIManager()
 *       .withBaseUrl("https://api.example.com")
 *       .withHeader("Authorization", "Bearer " + token)
 *       .withBody(requestBody)
 *       .execute(RequestType.POST, "/users");
 *
 *   response.then().statusCode(201);
 * </pre>
 */
public class RestAssuredAPIManager {

    private final ConfigManager config;

    private String baseUrl;
    private final Map<String, String> headers     = new HashMap<>();
    private final Map<String, String> queryParams = new HashMap<>();
    private final Map<String, String> pathParams  = new HashMap<>();
    private final Map<String, String> formParams  = new HashMap<>();
    private Object body;
    private ContentType contentType = ContentType.JSON;
    private boolean logRequest  = true;
    private boolean logResponse = true;
    private String authToken;

    public RestAssuredAPIManager() {
        this.config  = ConfigManager.getInstance();
        this.baseUrl = config.getApiBaseUrl();
        RestAssured.useRelaxedHTTPSValidation(); // Ignore SSL cert errors in test envs
    }

    // ------------------------------------------------------------------ //
    //  Builder methods
    // ------------------------------------------------------------------ //

    public RestAssuredAPIManager withBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
        return this;
    }

    public RestAssuredAPIManager withHeader(String name, String value) {
        this.headers.put(name, value);
        return this;
    }

    public RestAssuredAPIManager withHeaders(Map<String, String> headers) {
        this.headers.putAll(headers);
        return this;
    }

    public RestAssuredAPIManager withQueryParam(String name, String value) {
        this.queryParams.put(name, value);
        return this;
    }

    public RestAssuredAPIManager withPathParam(String name, String value) {
        this.pathParams.put(name, value);
        return this;
    }

    public RestAssuredAPIManager withFormParam(String name, String value) {
        this.formParams.put(name, value);
        return this;
    }

    public RestAssuredAPIManager withBody(Object body) {
        this.body = body;
        return this;
    }

    public RestAssuredAPIManager withContentType(ContentType contentType) {
        this.contentType = contentType;
        return this;
    }

    public RestAssuredAPIManager withBearerToken(String token) {
        this.authToken = token;
        this.headers.put("Authorization", "Bearer " + token);
        return this;
    }

    public RestAssuredAPIManager withBasicAuth(String username, String password) {
        this.headers.put("Authorization",
            "Basic " + java.util.Base64.getEncoder()
                .encodeToString((username + ":" + password).getBytes()));
        return this;
    }

    public RestAssuredAPIManager disableRequestLogging() {
        this.logRequest = false;
        return this;
    }

    public RestAssuredAPIManager disableResponseLogging() {
        this.logResponse = false;
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Execution
    // ------------------------------------------------------------------ //

    /**
     * Execute the HTTP request.
     *
     * @param method   HTTP method
     * @param endpoint relative path (appended to baseUrl)
     * @return the full RestAssured {@link Response}
     */
    public Response execute(RequestType method, String endpoint) {
        String fullUrl = baseUrl + endpoint;
        LoggerManager.step("API " + method + " " + fullUrl);

        RequestSpecification spec = buildSpec();
        Response response;

        switch (method) {
            case GET:     response = spec.get(fullUrl);             break;
            case POST:    response = spec.post(fullUrl);            break;
            case PUT:     response = spec.put(fullUrl);             break;
            case PATCH:   response = spec.patch(fullUrl);           break;
            case DELETE:  response = spec.delete(fullUrl);          break;
            case HEAD:    response = spec.head(fullUrl);            break;
            case OPTIONS: response = spec.options(fullUrl);         break;
            default:
                throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        }

        LoggerManager.info("API Response: " + response.getStatusCode() + " " + method + " " + fullUrl);
        return response;
    }

    /**
     * Convenience shortcut: GET.
     */
    public Response get(String endpoint) {
        return execute(RequestType.GET, endpoint);
    }

    /**
     * Convenience shortcut: POST.
     */
    public Response post(String endpoint, Object requestBody) {
        return withBody(requestBody).execute(RequestType.POST, endpoint);
    }

    /**
     * Convenience shortcut: PUT.
     */
    public Response put(String endpoint, Object requestBody) {
        return withBody(requestBody).execute(RequestType.PUT, endpoint);
    }

    /**
     * Convenience shortcut: DELETE.
     */
    public Response delete(String endpoint) {
        return execute(RequestType.DELETE, endpoint);
    }

    /**
     * Upload a file via multipart/form-data.
     */
    public Response uploadFile(String endpoint, File file, String controlName) {
        RequestSpecification spec = RestAssured.given()
            .headers(headers)
            .multiPart(controlName, file);

        if (logRequest) spec = spec.log().all();
        Response response = spec.post(baseUrl + endpoint);
        if (logResponse) response.then().log().all();
        return response;
    }

    // ------------------------------------------------------------------ //
    //  Assertion helpers
    // ------------------------------------------------------------------ //

    /**
     * Assert that the response status code matches.
     */
    public void assertStatusCode(Response response, int expectedCode) {
        int actual = response.getStatusCode();
        if (actual != expectedCode) {
            throw new AssertionError(
                "Expected status code " + expectedCode + " but got " + actual +
                "\nResponse body: " + response.getBody().asString()
            );
        }
        LoggerManager.pass("Status code assertion passed: " + expectedCode);
    }

    /**
     * Assert that the response body contains a given string.
     */
    public void assertBodyContains(Response response, String expectedText) {
        String body = response.getBody().asString();
        if (!body.contains(expectedText)) {
            throw new AssertionError(
                "Response body does not contain: '" + expectedText + "'\nActual: " + body
            );
        }
        LoggerManager.pass("Body contains assertion passed: '" + expectedText + "'");
    }

    /**
     * Extract a JSON path value from the response.
     *
     * @param response  the HTTP response
     * @param jsonPath  dot-notation path, e.g. "data.user.id"
     * @return the value as a String
     */
    public String extractJsonValue(Response response, String jsonPath) {
        return response.jsonPath().getString(jsonPath);
    }

    // ------------------------------------------------------------------ //
    //  Private helpers
    // ------------------------------------------------------------------ //

    private RequestSpecification buildSpec() {
        RequestSpecification spec = RestAssured.given()
            .contentType(contentType)
            .headers(headers)
            .queryParams(queryParams)
            .pathParams(pathParams);

        if (!formParams.isEmpty()) {
            spec = spec.formParams(formParams);
        }

        if (body != null) {
            spec = spec.body(body);
        }

        if (logRequest)  spec = spec.log().all();
        if (logResponse) spec = spec.then().log().ifError().given();

        return spec;
    }
}
