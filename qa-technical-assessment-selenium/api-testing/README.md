# Part 1: API Testing and Automation - Documentation

## Overview
This section contains automated tests for the Alpha Vantage Stock API using Rest Assured framework with TestNG and Maven.

## Manual Testing Findings

### 1. API Endpoints Tested

#### Endpoint 1: TIME_SERIES_DAILY
- **URL**: `GET /query?function=TIME_SERIES_DAILY&symbol=IBM&apikey=YOUR_API_KEY`
- **Purpose**: Retrieves daily stock price data
- **Expected Response**: JSON with metadata and time series data
- **Findings**: 
  - ✅ Returns 200 status code
  - ✅ Provides comprehensive daily trading data
  - ⚠️ Rate limited to 5 calls per minute (free tier)
  - ⚠️ Inconsistent error messages for invalid symbols

#### Endpoint 2: GLOBAL_QUOTE
- **URL**: `GET /query?function=GLOBAL_QUOTE&symbol=IBM&apikey=YOUR_API_KEY`
- **Purpose**: Retrieves current stock quote information
- **Expected Response**: JSON with latest price, volume, and trading data
- **Findings**:
  - ✅ Returns real-time quote data
  - ✅ Fast response time (<2 seconds)
  - ⚠️ Rate limiting applies

### 2. API Documentation Issues Found

| Issue # | Severity | Description | Expected Behavior |
|---------|----------|-------------|-------------------|
| DOC-001 | Medium | Rate limit information not clearly visible in main documentation | Should prominently display rate limits (5 calls/min for free tier) |
| DOC-002 | Low | Error response format not documented | Should document standard error response structure |
| DOC-003 | Medium | Missing examples for edge cases (invalid symbols, missing params) | Should include negative test examples |
| DOC-004 | Low | Response time SLA not mentioned | Should specify expected response times |
| DOC-005 | High | No clear documentation on API key acquisition process in tutorials | Should have step-by-step guide with screenshots |

### 3. Bugs/Defects Identified

#### Bug Report 1: Inconsistent Error Messages
- **Severity**: Low
- **Description**: Different error message formats for similar error conditions
- **Steps to Reproduce**:
  1. Call API with invalid symbol: `INVALIDSTOCK999`
  2. Call API with empty symbol parameter
  3. Compare error message formats
- **Expected Result**: Consistent error message format with error code
- **Actual Result**: Sometimes returns empty object, sometimes error message, sometimes note about rate limits
- **Impact**: Makes error handling difficult for API consumers

#### Bug Report 2: Missing Parameter Returns 200 OK
- **Severity**: Medium
- **Description**: API returns 200 status code even when required parameters are missing
- **Steps to Reproduce**:
  1. Call API without 'symbol' parameter: `/query?function=TIME_SERIES_DAILY&apikey=KEY`
- **Expected Result**: 400 Bad Request with clear error message
- **Actual Result**: 200 OK with error message in response body
- **Impact**: Not RESTful; violates HTTP standards for error handling

#### Bug Report 3: Rate Limit Message Ambiguous
- **Severity**: Low
- **Description**: Rate limit exceeded message doesn't specify when to retry
- **Steps to Reproduce**:
  1. Make 6 consecutive API calls rapidly
- **Expected Result**: Error message with retry-after header or timestamp
- **Actual Result**: Generic "Thank you for using Alpha Vantage!" message
- **Impact**: Users don't know when they can retry requests

## Automated Test Cases

### Test Suite Overview
Total Tests: 8
- Positive Tests: 2
- Negative Tests: 2
- Edge Cases: 4

### Test Case Details

| Test ID | Test Name | Type | Priority | Description |
|---------|-----------|------|----------|-------------|
| TC-001 | testTimeSeriesDailyPositive | Positive | High | Validates TIME_SERIES_DAILY returns correct data structure |
| TC-002 | testGlobalQuotePositive | Positive | High | Validates GLOBAL_QUOTE returns current quote data |
| TC-003 | testInvalidAPIKey | Negative | High | Verifies error handling for invalid API key |
| TC-004 | testInvalidSymbol | Negative | Medium | Verifies behavior with invalid stock symbol |
| TC-005 | testMissingRequiredParameters | Edge Case | High | Tests API behavior when required params missing |
| TC-006 | testRateLimiting | Edge Case | Medium | Validates rate limiting enforcement |
| TC-007 | testResponseTimePerformance | Performance | Medium | Ensures response time < 10 seconds |
| TC-008 | testContentTypeValidation | Validation | Low | Verifies correct Content-Type header |

## Setup Instructions

### Prerequisites
- Java JDK 11 or higher
- Maven 3.6+
- Alpha Vantage API Key (get from https://www.alphavantage.co/support/#api-key)

### Local Setup

1. **Clone the repository**
   ```bash
   cd api-testing
   ```

2. **Configure API Key**
   
   Option 1: Environment Variable (Recommended)
   ```bash
   export ALPHA_VANTAGE_API_KEY=your_api_key_here
   ```

   Option 2: Update config.properties
   ```properties
   # src/test/resources/config.properties
   api.key=your_api_key_here
   ```

3. **Install Dependencies**
   ```bash
   mvn clean install
   ```

4. **Run Tests**
   ```bash
   mvn test
   ```

5. **View Reports**
   - HTML Report: `test-output/extent-report.html`
   - TestNG Report: `test-output/index.html`
   - Surefire Reports: `target/surefire-reports/`

### Running Specific Tests

```bash
# Run specific test class
mvn test -Dtest=AlphaVantageAPITests

# Run specific test method
mvn test -Dtest=AlphaVantageAPITests#testTimeSeriesDailyPositive
```

## CI/CD Integration

### GitLab CI/CD Setup

1. **Add CI/CD Variables**
   - Go to GitLab Project → Settings → CI/CD → Variables
   - Add variable: `ALPHA_VANTAGE_API_KEY` with your API key
   - Mark as protected and masked

2. **Pipeline Configuration**
   The `.gitlab-ci.yml` file configures:
   - Automated test execution on every push/MR
   - Test report generation
   - Artifact preservation (30 days)
   - JUnit XML reports for GitLab integration

3. **Pipeline Stages**
   - **test**: Executes all API tests using Maven
   - **report**: Generates and stores HTML reports

4. **Viewing Results**
   - Pipeline status: Available in GitLab UI
   - Test reports: Download from job artifacts
   - JUnit results: Visible in merge request widget

### Pipeline Triggers
- Runs on: `main` branch and all merge requests
- Manual trigger: Available via GitLab UI

## Test Reports

### Extent Reports
- Location: `test-output/extent-report.html`
- Features:
  - Visual dashboard with pass/fail statistics
  - Detailed test execution logs
  - Response time metrics
  - Request/response details

### Surefire Reports
- Location: `target/surefire-reports/`
- Format: XML (JUnit compatible)
- Integration: GitLab CI/CD native support

## Best Practices Implemented

1. ✅ **Configuration Management**: Externalized config in properties file
2. ✅ **Environment Variables**: Secure API key management
3. ✅ **Test Independence**: Each test is independent and can run in any order
4. ✅ **Logging**: Comprehensive request/response logging
5. ✅ **Assertions**: Multiple assertion types for thorough validation
6. ✅ **Reporting**: Dual reporting (Extent + Surefire)
7. ✅ **CI/CD Ready**: Fully automated pipeline configuration
8. ✅ **Test Data Management**: Separated test data from test logic

## Troubleshooting

### Common Issues

**Issue: API Rate Limit Exceeded**
- Solution: Wait 1 minute between test runs or use demo API key for testing

**Issue: Tests Failing with 401 Unauthorized**
- Solution: Verify API key is correctly set in environment variable or config file

**Issue: Maven Dependencies Not Downloading**
- Solution: Check internet connection and Maven settings.xml configuration

**Issue: Tests Passing Locally but Failing in CI/CD**
- Solution: Ensure ALPHA_VANTAGE_API_KEY is set in GitLab CI/CD variables

## Future Enhancements

1. Add JSON schema validation tests
2. Implement data-driven testing with CSV files
3. Add performance benchmarking tests
4. Implement mock server for offline testing
5. Add contract testing
6. Integrate with Allure reporting
7. Add API response caching validation tests

## Contact & Support

For issues or questions about this test suite, please create an issue in the GitLab repository.
