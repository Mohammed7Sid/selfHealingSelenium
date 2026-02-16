package com.qa.assessment.healing;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.util.*;

/**
 * Self-Healing Locator Strategy
 * 
 * This class implements an intelligent locator healing mechanism that:
 * 1. Attempts to find elements using primary locator
 * 2. If primary fails, tries alternative locator strategies
 * 3. Learns and updates successful locators
 * 4. Maintains a locator history for fallback
 * 5. Provides detailed healing reports
 */
public class SelfHealingElement {
    private static final Logger logger = LogManager.getLogger(SelfHealingElement.class);
    private WebDriver driver;
    private WebDriverWait wait;
    private LocatorStore locatorStore;
    private HealingReport healingReport;

    public SelfHealingElement(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        this.locatorStore = LocatorStore.getInstance();
        this.healingReport = HealingReport.getInstance();
    }

    /**
     * Find element with self-healing capability
     * 
     * @param elementName Logical name of the element
     * @param primaryLocator Primary locator to try first
     * @return WebElement if found
     */
    public WebElement findElement(String elementName, By primaryLocator) {
        logger.info("Attempting to find element: {}", elementName);

        try {
            // Try primary locator first
            WebElement element = wait.until(ExpectedConditions.presenceOfElementLocated(primaryLocator));
            logger.info("Element '{}' found using primary locator: {}", elementName, primaryLocator);
            
            // Store successful locator
            locatorStore.storeSuccessfulLocator(elementName, primaryLocator);
            
            return element;
        } catch (TimeoutException | NoSuchElementException e) {
            logger.warn("Primary locator failed for '{}': {}", elementName, primaryLocator);
            healingReport.recordHealingAttempt(elementName, primaryLocator, false);

            // Attempt healing
            return healElement(elementName, primaryLocator);
        }
    }

    /**
     * Attempt to heal the locator by trying alternative strategies
     */
    private WebElement healElement(String elementName, By failedLocator) {
        logger.info("Starting self-healing process for element: {}", elementName);

        // Try stored alternative locators first
        List<By> alternativeLocators = locatorStore.getAlternativeLocators(elementName);
        for (By altLocator : alternativeLocators) {
            try {
                WebElement element = driver.findElement(altLocator);
                if (element.isDisplayed()) {
                    logger.info("Element '{}' healed using stored locator: {}", elementName, altLocator);
                    healingReport.recordHealingAttempt(elementName, altLocator, true);
                    locatorStore.updatePrimaryLocator(elementName, altLocator);
                    return element;
                }
            } catch (Exception e) {
                logger.debug("Alternative locator failed: {}", altLocator);
            }
        }

        // Generate and try intelligent alternative locators
        List<By> generatedLocators = generateAlternativeLocators(failedLocator);
        for (By generatedLocator : generatedLocators) {
            try {
                WebElement element = driver.findElement(generatedLocator);
                if (element.isDisplayed()) {
                    logger.info("Element '{}' healed using generated locator: {}", elementName, generatedLocator);
                    healingReport.recordHealingAttempt(elementName, generatedLocator, true);
                    locatorStore.storeSuccessfulLocator(elementName, generatedLocator);
                    return element;
                }
            } catch (Exception e) {
                logger.debug("Generated locator failed: {}", generatedLocator);
            }
        }

        // If all healing attempts fail
        logger.error("Self-healing failed for element: {}", elementName);
        healingReport.recordHealingFailure(elementName, failedLocator);
        throw new NoSuchElementException("Element not found even after self-healing: " + elementName);
    }

    /**
     * Generate alternative locators based on the failed locator
     * 
     * Strategies:
     * 1. If ID failed, try name, class, or tag
     * 2. If XPath failed, try CSS or simplified XPath
     * 3. If CSS failed, try XPath alternatives
     * 4. Try partial matches (contains, starts-with)
     */
    private List<By> generateAlternativeLocators(By failedLocator) {
        List<By> alternatives = new ArrayList<>();
        String locatorString = failedLocator.toString();

        logger.debug("Generating alternative locators for: {}", locatorString);

        // Extract locator value
        if (locatorString.contains("By.id:")) {
            String id = extractLocatorValue(locatorString, "By.id:");
            alternatives.add(By.name(id));
            alternatives.add(By.cssSelector("#" + id));
            alternatives.add(By.xpath("//*[@id='" + id + "']"));
            alternatives.add(By.cssSelector("[id*='" + id + "']")); // Partial match
            
        } else if (locatorString.contains("By.name:")) {
            String name = extractLocatorValue(locatorString, "By.name:");
            alternatives.add(By.id(name));
            alternatives.add(By.cssSelector("[name='" + name + "']"));
            alternatives.add(By.xpath("//*[@name='" + name + "']"));
            
        } else if (locatorString.contains("By.cssSelector:")) {
            String css = extractLocatorValue(locatorString, "By.cssSelector:");
            // Convert CSS to XPath alternatives
            alternatives.addAll(cssToXPathAlternatives(css));
            
        } else if (locatorString.contains("By.xpath:")) {
            String xpath = extractLocatorValue(locatorString, "By.xpath:");
            // Generate XPath alternatives
            alternatives.addAll(generateXPathAlternatives(xpath));
            
        } else if (locatorString.contains("By.className:")) {
            String className = extractLocatorValue(locatorString, "By.className:");
            alternatives.add(By.cssSelector("." + className));
            alternatives.add(By.xpath("//*[@class='" + className + "']"));
            alternatives.add(By.cssSelector("[class*='" + className + "']")); // Partial match
            
        } else if (locatorString.contains("data-testid")) {
            String testId = extractTestId(locatorString);
            if (testId != null) {
                alternatives.add(By.cssSelector("[data-testid='" + testId + "']"));
                alternatives.add(By.xpath("//*[@data-testid='" + testId + "']"));
                alternatives.add(By.cssSelector("[data-test-id='" + testId + "']")); // Alternative attribute
            }
        }

        logger.debug("Generated {} alternative locators", alternatives.size());
        return alternatives;
    }

    /**
     * Convert CSS selector to XPath alternatives
     */
    private List<By> cssToXPathAlternatives(String css) {
        List<By> alternatives = new ArrayList<>();
        
        // Handle ID selector
        if (css.startsWith("#")) {
            String id = css.substring(1);
            alternatives.add(By.xpath("//*[@id='" + id + "']"));
            alternatives.add(By.id(id));
        }
        
        // Handle class selector
        if (css.startsWith(".")) {
            String className = css.substring(1);
            alternatives.add(By.xpath("//*[@class='" + className + "']"));
            alternatives.add(By.className(className));
        }
        
        // Handle attribute selector
        if (css.contains("[") && css.contains("]")) {
            String xpath = "//*" + css.replace("[", "[@").replace("=", "='").replace("]", "']");
            alternatives.add(By.xpath(xpath));
        }
        
        return alternatives;
    }

    /**
     * Generate XPath alternatives
     */
    private List<By> generateXPathAlternatives(String xpath) {
        List<By> alternatives = new ArrayList<>();
        
        // Try with contains() for partial match
        if (xpath.contains("@id=")) {
            String containsXPath = xpath.replace("@id=", "contains(@id,");
            alternatives.add(By.xpath(containsXPath));
        }
        
        // Try with starts-with()
        if (xpath.contains("@class=")) {
            String startsWithXPath = xpath.replace("@class=", "starts-with(@class,");
            alternatives.add(By.xpath(startsWithXPath));
        }
        
        // Try simplified XPath (remove position predicates)
        String simplifiedXPath = xpath.replaceAll("\\[\\d+\\]", "");
        if (!simplifiedXPath.equals(xpath)) {
            alternatives.add(By.xpath(simplifiedXPath));
        }
        
        // Try with text()
        if (!xpath.contains("text()")) {
            alternatives.add(By.xpath(xpath + "[text()]"));
        }
        
        return alternatives;
    }

    /**
     * Extract locator value from By.toString()
     */
    private String extractLocatorValue(String locatorString, String prefix) {
        int startIndex = locatorString.indexOf(prefix) + prefix.length();
        String value = locatorString.substring(startIndex).trim();
        // Remove trailing brackets or parentheses if present
        if (value.endsWith("]")) {
            value = value.substring(0, value.length() - 1);
        }
        return value.trim();
    }

    /**
     * Extract test ID from locator string
     */
    private String extractTestId(String locatorString) {
        if (locatorString.contains("data-testid")) {
            int start = locatorString.indexOf("data-testid") + "data-testid".length();
            String remaining = locatorString.substring(start);
            // Extract value between quotes
            int quoteStart = remaining.indexOf("'");
            int quoteEnd = remaining.indexOf("'", quoteStart + 1);
            if (quoteStart != -1 && quoteEnd != -1) {
                return remaining.substring(quoteStart + 1, quoteEnd);
            }
        }
        return null;
    }

    /**
     * Find all elements with self-healing
     */
    public List<WebElement> findElements(String elementName, By primaryLocator) {
        try {
            List<WebElement> elements = driver.findElements(primaryLocator);
            if (!elements.isEmpty()) {
                locatorStore.storeSuccessfulLocator(elementName, primaryLocator);
                return elements;
            } else {
                throw new NoSuchElementException("No elements found");
            }
        } catch (NoSuchElementException e) {
            logger.warn("Primary locator failed for elements '{}', attempting healing", elementName);
            return healElements(elementName, primaryLocator);
        }
    }

    /**
     * Heal multiple elements
     */
    private List<WebElement> healElements(String elementName, By failedLocator) {
        List<By> alternativeLocators = generateAlternativeLocators(failedLocator);
        
        for (By altLocator : alternativeLocators) {
            try {
                List<WebElement> elements = driver.findElements(altLocator);
                if (!elements.isEmpty()) {
                    logger.info("Elements '{}' healed using: {}", elementName, altLocator);
                    healingReport.recordHealingAttempt(elementName, altLocator, true);
                    locatorStore.storeSuccessfulLocator(elementName, altLocator);
                    return elements;
                }
            } catch (Exception e) {
                logger.debug("Alternative locator failed for elements: {}", altLocator);
            }
        }
        
        logger.error("Self-healing failed for elements: {}", elementName);
        return Collections.emptyList();
    }

    /**
     * Get healing statistics
     */
    public Map<String, Object> getHealingStatistics() {
        return healingReport.getStatistics();
    }

    /**
     * Generate healing report
     */
    public String generateHealingReport() {
        return healingReport.generateReport();
    }
}
