package com.qa.assessment.pages;

import com.qa.assessment.healing.SelfHealingElement;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * BasePage - Base class for all Page Objects
 * 
 * Features:
 * - Integrated self-healing element location
 * - Common web interactions
 * - Wait strategies
 * - Screenshot capabilities
 * - Error handling
 */
public class BasePage {
    protected static final Logger logger = LogManager.getLogger(BasePage.class);
    protected WebDriver driver;
    protected WebDriverWait wait;
    protected Actions actions;
    protected SelfHealingElement selfHealingElement;
    
    private static final int DEFAULT_TIMEOUT = 10;

    public BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(DEFAULT_TIMEOUT));
        this.actions = new Actions(driver);
        this.selfHealingElement = new SelfHealingElement(driver);
    }

    /**
     * Navigate to URL
     */
    public void navigateTo(String url) {
        logger.info("Navigating to: {}", url);
        driver.get(url);
        waitForPageLoad();
    }

    /**
     * Find element with self-healing
     */
    protected WebElement findElement(String elementName, By locator) {
        return selfHealingElement.findElement(elementName, locator);
    }

    /**
     * Find elements with self-healing
     */
    protected List<WebElement> findElements(String elementName, By locator) {
        return selfHealingElement.findElements(elementName, locator);
    }

    /**
     * Click element with self-healing
     */
    public void click(String elementName, By locator) {
        logger.info("Clicking element: {}", elementName);
        WebElement element = findElement(elementName, locator);
        waitForElementToBeClickable(element);
        element.click();
    }

    /**
     * Type text into element
     */
    public void type(String elementName, By locator, String text) {
        logger.info("Typing '{}' into element: {}", text, elementName);
        WebElement element = findElement(elementName, locator);
        element.clear();
        element.sendKeys(text);
    }

    /**
     * Get text from element
     */
    public String getText(String elementName, By locator) {
        WebElement element = findElement(elementName, locator);
        return element.getText();
    }

    /**
     * Check if element is displayed
     */
    public boolean isDisplayed(String elementName, By locator) {
        try {
            WebElement element = findElement(elementName, locator);
            return element.isDisplayed();
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    /**
     * Check if element is enabled
     */
    public boolean isEnabled(String elementName, By locator) {
        WebElement element = findElement(elementName, locator);
        return element.isEnabled();
    }

    /**
     * Wait for element to be visible
     */
    public WebElement waitForElementVisible(String elementName, By locator) {
        logger.debug("Waiting for element to be visible: {}", elementName);
        return wait.until(ExpectedConditions.visibilityOf(findElement(elementName, locator)));
    }

    /**
     * Wait for element to be clickable
     */
    public void waitForElementToBeClickable(WebElement element) {
        wait.until(ExpectedConditions.elementToBeClickable(element));
    }

    /**
     * Wait for page load
     */
    public void waitForPageLoad() {
        wait.until(driver -> ((JavascriptExecutor) driver)
            .executeScript("return document.readyState").equals("complete"));
    }

    /**
     * Scroll to element
     */
    public void scrollToElement(String elementName, By locator) {
        logger.debug("Scrolling to element: {}", elementName);
        WebElement element = findElement(elementName, locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", element);
    }

    /**
     * Hover over element
     */
    public void hoverOver(String elementName, By locator) {
        logger.info("Hovering over element: {}", elementName);
        WebElement element = findElement(elementName, locator);
        actions.moveToElement(element).perform();
    }

    /**
     * Select dropdown by visible text
     */
    public void selectByVisibleText(String elementName, By locator, String text) {
        logger.info("Selecting '{}' from dropdown: {}", text, elementName);
        WebElement element = findElement(elementName, locator);
        Select select = new Select(element);
        select.selectByVisibleText(text);
    }

    /**
     * Select dropdown by value
     */
    public void selectByValue(String elementName, By locator, String value) {
        logger.info("Selecting value '{}' from dropdown: {}", value, elementName);
        WebElement element = findElement(elementName, locator);
        Select select = new Select(element);
        select.selectByValue(value);
    }

    /**
     * Get attribute value
     */
    public String getAttribute(String elementName, By locator, String attribute) {
        WebElement element = findElement(elementName, locator);
        return element.getAttribute(attribute);
    }

    /**
     * Execute JavaScript
     */
    public Object executeJavaScript(String script, Object... args) {
        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    /**
     * Take screenshot
     */
    public byte[] takeScreenshot() {
        return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
    }

    /**
     * Get current URL
     */
    public String getCurrentURL() {
        return driver.getCurrentUrl();
    }

    /**
     * Get page title
     */
    public String getPageTitle() {
        return driver.getTitle();
    }

    /**
     * Refresh page
     */
    public void refreshPage() {
        logger.info("Refreshing page");
        driver.navigate().refresh();
        waitForPageLoad();
    }

    /**
     * Navigate back
     */
    public void navigateBack() {
        logger.info("Navigating back");
        driver.navigate().back();
        waitForPageLoad();
    }

    /**
     * Navigate forward
     */
    public void navigateForward() {
        logger.info("Navigating forward");
        driver.navigate().forward();
        waitForPageLoad();
    }

    /**
     * Switch to frame
     */
    public void switchToFrame(String elementName, By locator) {
        logger.info("Switching to frame: {}", elementName);
        WebElement frameElement = findElement(elementName, locator);
        driver.switchTo().frame(frameElement);
    }

    /**
     * Switch to default content
     */
    public void switchToDefaultContent() {
        logger.info("Switching to default content");
        driver.switchTo().defaultContent();
    }

    /**
     * Accept alert
     */
    public void acceptAlert() {
        logger.info("Accepting alert");
        wait.until(ExpectedConditions.alertIsPresent());
        driver.switchTo().alert().accept();
    }

    /**
     * Dismiss alert
     */
    public void dismissAlert() {
        logger.info("Dismissing alert");
        wait.until(ExpectedConditions.alertIsPresent());
        driver.switchTo().alert().dismiss();
    }

    /**
     * Get alert text
     */
    public String getAlertText() {
        wait.until(ExpectedConditions.alertIsPresent());
        return driver.switchTo().alert().getText();
    }

    /**
     * Wait for specified time
     */
    public void waitFor(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            logger.error("Wait interrupted", e);
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Check if element exists (without throwing exception)
     */
    public boolean elementExists(String elementName, By locator) {
        try {
            findElement(elementName, locator);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Get count of elements
     */
    public int getElementCount(String elementName, By locator) {
        return findElements(elementName, locator).size();
    }

    /**
     * Verify URL contains text
     */
    public boolean urlContains(String text) {
        return getCurrentURL().contains(text);
    }

    /**
     * Verify title contains text
     */
    public boolean titleContains(String text) {
        return getPageTitle().contains(text);
    }

    /**
     * Get self-healing statistics
     */
    public String getHealingReport() {
        return selfHealingElement.generateHealingReport();
    }

    /**
     * Log healing statistics
     */
    public void logHealingStatistics() {
        logger.info("Healing Statistics: {}", selfHealingElement.getHealingStatistics());
    }
}
