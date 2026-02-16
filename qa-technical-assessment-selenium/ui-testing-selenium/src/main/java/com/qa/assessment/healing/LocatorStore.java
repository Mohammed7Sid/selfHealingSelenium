package com.qa.assessment.healing;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Locator Store - Stores and manages successful locators
 * 
 * Features:
 * - Stores successful locators for reuse
 * - Maintains locator history
 * - Persists locators to file for future runs
 * - Thread-safe operations
 */
public class LocatorStore {
    private static final Logger logger = LogManager.getLogger(LocatorStore.class);
    private static LocatorStore instance;
    private static final String LOCATOR_STORE_FILE = "locator-store.json";
    
    private Map<String, LocatorInfo> locatorMap;
    private Gson gson;

    private LocatorStore() {
        this.locatorMap = new ConcurrentHashMap<>();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        loadLocatorsFromFile();
    }

    public static synchronized LocatorStore getInstance() {
        if (instance == null) {
            instance = new LocatorStore();
        }
        return instance;
    }

    /**
     * Store a successful locator
     */
    public void storeSuccessfulLocator(String elementName, By locator) {
        LocatorInfo info = locatorMap.getOrDefault(elementName, new LocatorInfo(elementName));
        info.addSuccessfulLocator(locator);
        locatorMap.put(elementName, info);
        
        logger.debug("Stored successful locator for '{}': {}", elementName, locator);
        saveLocatorsToFile();
    }

    /**
     * Get alternative locators for an element
     */
    public List<By> getAlternativeLocators(String elementName) {
        LocatorInfo info = locatorMap.get(elementName);
        if (info != null) {
            return info.getAlternativeLocators();
        }
        return new ArrayList<>();
    }

    /**
     * Update primary locator after successful healing
     */
    public void updatePrimaryLocator(String elementName, By newPrimaryLocator) {
        LocatorInfo info = locatorMap.getOrDefault(elementName, new LocatorInfo(elementName));
        info.setPrimaryLocator(newPrimaryLocator);
        locatorMap.put(elementName, info);
        
        logger.info("Updated primary locator for '{}': {}", elementName, newPrimaryLocator);
        saveLocatorsToFile();
    }

    /**
     * Get the most successful locator for an element
     */
    public By getMostSuccessfulLocator(String elementName) {
        LocatorInfo info = locatorMap.get(elementName);
        if (info != null && info.getPrimaryLocator() != null) {
            return info.getPrimaryLocator();
        }
        return null;
    }

    /**
     * Save locators to JSON file for persistence
     */
    private void saveLocatorsToFile() {
        try (Writer writer = new FileWriter(LOCATOR_STORE_FILE)) {
            Map<String, SerializableLocatorInfo> serializableMap = new HashMap<>();
            
            for (Map.Entry<String, LocatorInfo> entry : locatorMap.entrySet()) {
                serializableMap.put(entry.getKey(), entry.getValue().toSerializable());
            }
            
            gson.toJson(serializableMap, writer);
            logger.debug("Locators saved to file: {}", LOCATOR_STORE_FILE);
        } catch (IOException e) {
            logger.error("Failed to save locators to file", e);
        }
    }

    /**
     * Load locators from JSON file
     */
    private void loadLocatorsFromFile() {
        File file = new File(LOCATOR_STORE_FILE);
        if (!file.exists()) {
            logger.info("Locator store file not found, starting fresh");
            return;
        }

        try (Reader reader = new FileReader(file)) {
            Type type = new TypeToken<Map<String, SerializableLocatorInfo>>(){}.getType();
            Map<String, SerializableLocatorInfo> serializableMap = gson.fromJson(reader, type);
            
            if (serializableMap != null) {
                for (Map.Entry<String, SerializableLocatorInfo> entry : serializableMap.entrySet()) {
                    locatorMap.put(entry.getKey(), LocatorInfo.fromSerializable(entry.getValue()));
                }
                logger.info("Loaded {} locators from file", locatorMap.size());
            }
        } catch (IOException e) {
            logger.error("Failed to load locators from file", e);
        }
    }

    /**
     * Clear all stored locators
     */
    public void clear() {
        locatorMap.clear();
        File file = new File(LOCATOR_STORE_FILE);
        if (file.exists()) {
            file.delete();
        }
        logger.info("Locator store cleared");
    }

    /**
     * Get statistics about stored locators
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalElements", locatorMap.size());
        stats.put("elementsWithAlternatives", 
            locatorMap.values().stream()
                .filter(info -> info.getAlternativeLocators().size() > 1)
                .count()
        );
        return stats;
    }

    /**
     * Inner class to hold locator information
     */
    public static class LocatorInfo {
        private String elementName;
        private By primaryLocator;
        private List<By> alternativeLocators;
        private Map<String, Integer> locatorSuccessCount;

        public LocatorInfo(String elementName) {
            this.elementName = elementName;
            this.alternativeLocators = new ArrayList<>();
            this.locatorSuccessCount = new HashMap<>();
        }

        public void addSuccessfulLocator(By locator) {
            String locatorKey = locator.toString();
            locatorSuccessCount.put(locatorKey, locatorSuccessCount.getOrDefault(locatorKey, 0) + 1);
            
            if (primaryLocator == null) {
                primaryLocator = locator;
            }
            
            if (!alternativeLocators.contains(locator)) {
                alternativeLocators.add(locator);
            }
        }

        public void setPrimaryLocator(By locator) {
            this.primaryLocator = locator;
        }

        public By getPrimaryLocator() {
            return primaryLocator;
        }

        public List<By> getAlternativeLocators() {
            return new ArrayList<>(alternativeLocators);
        }

        public SerializableLocatorInfo toSerializable() {
            SerializableLocatorInfo serializable = new SerializableLocatorInfo();
            serializable.elementName = this.elementName;
            serializable.primaryLocator = this.primaryLocator != null ? this.primaryLocator.toString() : null;
            serializable.alternativeLocators = new ArrayList<>();
            for (By locator : this.alternativeLocators) {
                serializable.alternativeLocators.add(locator.toString());
            }
            serializable.locatorSuccessCount = new HashMap<>(this.locatorSuccessCount);
            return serializable;
        }

        public static LocatorInfo fromSerializable(SerializableLocatorInfo serializable) {
            LocatorInfo info = new LocatorInfo(serializable.elementName);
            
            if (serializable.primaryLocator != null) {
                info.primaryLocator = parseLocator(serializable.primaryLocator);
            }
            
            for (String locatorStr : serializable.alternativeLocators) {
                By locator = parseLocator(locatorStr);
                if (locator != null) {
                    info.alternativeLocators.add(locator);
                }
            }
            
            info.locatorSuccessCount = new HashMap<>(serializable.locatorSuccessCount);
            return info;
        }

        private static By parseLocator(String locatorString) {
            // Parse By.toString() format back to By object
            if (locatorString.contains("By.id:")) {
                return By.id(extractValue(locatorString, "By.id:"));
            } else if (locatorString.contains("By.name:")) {
                return By.name(extractValue(locatorString, "By.name:"));
            } else if (locatorString.contains("By.cssSelector:")) {
                return By.cssSelector(extractValue(locatorString, "By.cssSelector:"));
            } else if (locatorString.contains("By.xpath:")) {
                return By.xpath(extractValue(locatorString, "By.xpath:"));
            } else if (locatorString.contains("By.className:")) {
                return By.className(extractValue(locatorString, "By.className:"));
            } else if (locatorString.contains("By.tagName:")) {
                return By.tagName(extractValue(locatorString, "By.tagName:"));
            }
            return null;
        }

        private static String extractValue(String locatorString, String prefix) {
            int startIndex = locatorString.indexOf(prefix) + prefix.length();
            return locatorString.substring(startIndex).trim();
        }
    }

    /**
     * Serializable version of LocatorInfo for JSON storage
     */
    public static class SerializableLocatorInfo {
        public String elementName;
        public String primaryLocator;
        public List<String> alternativeLocators;
        public Map<String, Integer> locatorSuccessCount;
    }
}
