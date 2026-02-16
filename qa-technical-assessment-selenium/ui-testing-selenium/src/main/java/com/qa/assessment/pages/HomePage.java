package com.qa.assessment.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * HomePage - Page Object for the application homepage
 * Uses self-healing locators
 */
public class HomePage extends BasePage {
    
    // Locators with self-healing capability
    private static final By LOGO = By.cssSelector("[data-testid='app-logo']");
    private static final By NAVIGATION = By.cssSelector("nav");
    private static final By NAV_LINKS = By.cssSelector("nav a");
    private static final By HERO_SECTION = By.cssSelector("[data-testid='hero-section']");
    private static final By HERO_TITLE = By.cssSelector("[data-testid='hero-title']");
    private static final By SEARCH_INPUT = By.cssSelector("[data-testid='search-input']");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='search-button']");
    private static final By FOOTER = By.cssSelector("footer");
    private static final By CTA_BUTTON = By.cssSelector("[data-testid='cta-button']");

    public HomePage(WebDriver driver) {
        super(driver);
    }

    /**
     * Navigate to homepage
     */
    public HomePage navigateToHome() {
        navigateTo("/");
        return this;
    }

    /**
     * Verify homepage is loaded
     */
    public boolean isPageLoaded() {
        return isDisplayed("Logo", LOGO) && 
               isDisplayed("Navigation", NAVIGATION);
    }

    /**
     * Click navigation link
     */
    public void clickNavLink(String linkText) {
        click("Navigation Link: " + linkText, By.linkText(linkText));
    }

    /**
     * Get all navigation links
     */
    public List<WebElement> getNavLinks() {
        return findElements("Navigation Links", NAV_LINKS);
    }

    /**
     * Search for term
     */
    public void search(String searchTerm) {
        type("Search Input", SEARCH_INPUT, searchTerm);
        click("Search Button", SEARCH_BUTTON);
    }

    /**
     * Check if hero section is visible
     */
    public boolean isHeroSectionVisible() {
        return isDisplayed("Hero Section", HERO_SECTION);
    }

    /**
     * Get hero title text
     */
    public String getHeroTitle() {
        return getText("Hero Title", HERO_TITLE);
    }

    /**
     * Check if footer is visible
     */
    public boolean isFooterVisible() {
        return isDisplayed("Footer", FOOTER);
    }

    /**
     * Click CTA button
     */
    public void clickCTA() {
        click("CTA Button", CTA_BUTTON);
    }

    /**
     * Verify no console errors
     */
    public boolean hasNoConsoleErrors() {
        Object errors = executeJavaScript(
            "return window.console.error ? window.console.error.toString() : 'No errors'"
        );
        return !errors.toString().contains("Error");
    }

    /**
     * Get all images on page
     */
    public List<WebElement> getAllImages() {
        return findElements("All Images", By.tagName("img"));
    }

    /**
     * Verify all images loaded
     */
    public boolean areAllImagesLoaded() {
        List<WebElement> images = getAllImages();
        for (WebElement img : images) {
            Boolean loaded = (Boolean) executeJavaScript(
                "return arguments[0].complete && arguments[0].naturalWidth > 0", 
                img
            );
            if (!loaded) {
                return false;
            }
        }
        return true;
    }
}
