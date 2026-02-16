package com.qa.assessment.tests;

import com.aventstack.extentreports.Status;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class AlphaVantageAPITests extends BaseTest {

    // Test 1: Positive Test - Valid TIME_SERIES_DAILY Request
    @Test(priority = 1, description = "Verify TIME_SERIES_DAILY endpoint returns valid daily stock data")
    public void testTimeSeriesDailyPositive() {
        test = extent.createTest("Valid TIME_SERIES_DAILY Request");
        test.log(Status.INFO, "Testing TIME_SERIES_DAILY endpoint with valid parameters");

        Response response = request
                .queryParam("function", "TIME_SERIES_DAILY")
                .queryParam("symbol", "IBM")
                .when()
                .get("/query");

        test.log(Status.INFO, "Response Status Code: " + response.getStatusCode());

        // Assertions
        Assert.assertEquals(response.getStatusCode(), 200, "Status code should be 200");
        Assert.assertTrue(response.getTime() < 5000, "Response time should be less than 5 seconds");
        
        response.then()
                .assertThat()
                .body("Meta Data", notNullValue())
                .body("Meta Data.\"1. Information\"", containsString("Daily"))
                .body("Meta Data.\"2. Symbol\"", equalTo("IBM"))
                .body("Time Series (Daily)", notNullValue());

        test.log(Status.PASS, "TIME_SERIES_DAILY endpoint returned valid data");
    }

    // Test 2: Positive Test - Valid GLOBAL_QUOTE Request
    @Test(priority = 2, description = "Verify GLOBAL_QUOTE endpoint returns current stock quote")
    public void testGlobalQuotePositive() {
        test = extent.createTest("Valid GLOBAL_QUOTE Request");
        test.log(Status.INFO, "Testing GLOBAL_QUOTE endpoint with valid parameters");

        Response response = request
                .queryParam("function", "GLOBAL_QUOTE")
                .queryParam("symbol", "MSFT")
                .when()
                .get("/query");

        test.log(Status.INFO, "Response Status Code: " + response.getStatusCode());

        // Assertions
        Assert.assertEquals(response.getStatusCode(), 200, "Status code should be 200");
        
        response.then()
                .assertThat()
                .body("Global Quote", notNullValue())
                .body("Global Quote.\"01. symbol\"", equalTo("MSFT"))
                .body("Global Quote.\"05. price\"", notNullValue())
                .body("Global Quote.\"02. open\"", notNullValue());

        test.log(Status.PASS, "GLOBAL_QUOTE endpoint returned valid quote data");
    }

    // Test 3: Negative Test - Invalid API Key
    @Test(priority = 3, description = "Verify API returns error for invalid API key")
    public void testInvalidAPIKey() {
        test = extent.createTest("Invalid API Key Test");
        test.log(Status.INFO, "Testing with invalid API key");

        Response response = RestAssured.given()
                .queryParam("function", "TIME_SERIES_DAILY")
                .queryParam("symbol", "IBM")
                .queryParam("apikey", "INVALID_KEY_12345")
                .when()
                .get("/query");

        test.log(Status.INFO, "Response: " + response.asString());

        // Assertions - API should return error message
        Assert.assertEquals(response.getStatusCode(), 200); // API returns 200 even for errors
        
        String responseBody = response.asString();
        Assert.assertTrue(
            responseBody.contains("Error Message") || 
            responseBody.contains("Invalid API call") ||
            responseBody.contains("premium endpoint"),
            "Response should contain error message"
        );

        test.log(Status.PASS, "API correctly handled invalid API key");
    }

    // Test 4: Negative Test - Invalid Symbol
    @Test(priority = 4, description = "Verify API handles invalid stock symbol")
    public void testInvalidSymbol() {
        test = extent.createTest("Invalid Stock Symbol Test");
        test.log(Status.INFO, "Testing with invalid stock symbol");

        Response response = request
                .queryParam("function", "GLOBAL_QUOTE")
                .queryParam("symbol", "INVALIDSTOCK999")
                .when()
                .get("/query");

        test.log(Status.INFO, "Response: " + response.asString());

        Assert.assertEquals(response.getStatusCode(), 200);
        
        // API may return empty data or error message
        String responseBody = response.asString();
        boolean hasValidResponse = responseBody.contains("Global Quote") || 
                                   responseBody.contains("Error Message") ||
                                   responseBody.contains("Note");

        Assert.assertTrue(hasValidResponse, "API should handle invalid symbol gracefully");
        test.log(Status.PASS, "API handled invalid symbol correctly");
    }

    // Test 5: Edge Case - Missing Required Parameters
    @Test(priority = 5, description = "Verify API returns error when required parameters are missing")
    public void testMissingRequiredParameters() {
        test = extent.createTest("Missing Required Parameters Test");
        test.log(Status.INFO, "Testing without required symbol parameter");

        Response response = request
                .queryParam("function", "TIME_SERIES_DAILY")
                // Intentionally missing symbol parameter
                .when()
                .get("/query");

        test.log(Status.INFO, "Response: " + response.asString());

        Assert.assertEquals(response.getStatusCode(), 200);
        
        String responseBody = response.asString();
        Assert.assertTrue(
            responseBody.contains("Error Message") || 
            responseBody.contains("Invalid API call") ||
            responseBody.contains("missing"),
            "Response should indicate missing required parameter"
        );

        test.log(Status.PASS, "API correctly handled missing parameters");
    }

    // Test 6: Edge Case - Rate Limit Testing
    @Test(priority = 6, description = "Verify API rate limiting behavior")
    public void testRateLimiting() {
        test = extent.createTest("Rate Limit Test");
        test.log(Status.INFO, "Testing API rate limiting");

        // Make multiple rapid requests
        int requestCount = 6;
        int rateLimitHits = 0;

        for (int i = 0; i < requestCount; i++) {
            Response response = request
                    .queryParam("function", "GLOBAL_QUOTE")
                    .queryParam("symbol", "IBM")
                    .when()
                    .get("/query");

            String responseBody = response.asString();
            if (responseBody.contains("rate limit") || 
                responseBody.contains("Thank you for using Alpha Vantage")) {
                rateLimitHits++;
            }
        }

        test.log(Status.INFO, "Rate limit responses: " + rateLimitHits + " out of " + requestCount);
        test.log(Status.PASS, "Rate limiting test completed");
    }

    // Test 7: Response Time Performance Test
    @Test(priority = 7, description = "Verify API response time is within acceptable limits")
    public void testResponseTimePerformance() {
        test = extent.createTest("Response Time Performance Test");
        test.log(Status.INFO, "Testing API response time");

        long startTime = System.currentTimeMillis();
        
        Response response = request
                .queryParam("function", "GLOBAL_QUOTE")
                .queryParam("symbol", "AAPL")
                .when()
                .get("/query");

        long endTime = System.currentTimeMillis();
        long responseTime = endTime - startTime;

        test.log(Status.INFO, "Response time: " + responseTime + "ms");

        Assert.assertEquals(response.getStatusCode(), 200);
        Assert.assertTrue(responseTime < 10000, 
            "Response time should be less than 10 seconds. Actual: " + responseTime + "ms");

        test.log(Status.PASS, "Response time is within acceptable limits");
    }

    // Test 8: Content Type Validation
    @Test(priority = 8, description = "Verify API returns correct content type")
    public void testContentTypeValidation() {
        test = extent.createTest("Content Type Validation Test");
        test.log(Status.INFO, "Testing API content type header");

        Response response = request
                .queryParam("function", "GLOBAL_QUOTE")
                .queryParam("symbol", "GOOGL")
                .when()
                .get("/query");

        String contentType = response.getContentType();
        test.log(Status.INFO, "Content Type: " + contentType);

        Assert.assertTrue(
            contentType.contains("application/json") || 
            contentType.contains("text/plain"),
            "Content type should be JSON or text"
        );

        test.log(Status.PASS, "Content type validation passed");
    }
}
