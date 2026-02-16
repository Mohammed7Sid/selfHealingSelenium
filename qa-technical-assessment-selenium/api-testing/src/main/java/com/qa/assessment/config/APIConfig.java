package com.qa.assessment.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class APIConfig {
    private static Properties properties;
    private static final String CONFIG_FILE = "src/test/resources/config.properties";

    static {
        try {
            properties = new Properties();
            FileInputStream fis = new FileInputStream(CONFIG_FILE);
            properties.load(fis);
            fis.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String getBaseURL() {
        return properties.getProperty("base.url");
    }

    public static String getAPIKey() {
        String apiKey = System.getenv("ALPHA_VANTAGE_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = properties.getProperty("api.key");
        }
        return apiKey;
    }

    public static int getTimeout() {
        return Integer.parseInt(properties.getProperty("timeout", "30000"));
    }
}
