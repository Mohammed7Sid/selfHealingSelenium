package com.qa.assessment.tests;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.qa.assessment.config.APIConfig;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.*;

import java.io.File;

public class BaseTest {
    protected static ExtentReports extent;
    protected static ExtentTest test;
    protected RequestSpecification request;

    @BeforeSuite
    public void setupReport() {
        ExtentSparkReporter sparkReporter = new ExtentSparkReporter("test-output/extent-report.html");
        sparkReporter.config().setTheme(Theme.STANDARD);
        sparkReporter.config().setDocumentTitle("Alpha Vantage API Test Report");
        sparkReporter.config().setReportName("API Automation Test Results");

        extent = new ExtentReports();
        extent.attachReporter(sparkReporter);
        extent.setSystemInfo("Environment", "QA");
        extent.setSystemInfo("Tester", "SDET Assessment");
    }

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = APIConfig.getBaseURL();
    }

    @BeforeMethod
    public void setupRequest() {
        request = RestAssured.given()
                .queryParam("apikey", APIConfig.getAPIKey())
                .header("Content-Type", "application/json")
                .log().all();
    }

    @AfterSuite
    public void tearDownReport() {
        if (extent != null) {
            extent.flush();
        }
    }

    protected Response executeRequest(String endpoint) {
        return request.when().get(endpoint).then().log().all().extract().response();
    }
}
