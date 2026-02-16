package com.qa.assessment.healing;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Healing Report - Tracks and reports healing attempts
 * 
 * Features:
 * - Records all healing attempts
 * - Tracks success/failure rates
 * - Generates detailed healing reports
 * - Provides healing statistics
 */
public class HealingReport {
    private static final Logger logger = LogManager.getLogger(HealingReport.class);
    private static HealingReport instance;
    
    private List<HealingAttempt> healingAttempts;
    private Map<String, HealingStats> elementStats;
    private DateTimeFormatter formatter;

    private HealingReport() {
        this.healingAttempts = Collections.synchronizedList(new ArrayList<>());
        this.elementStats = new ConcurrentHashMap<>();
        this.formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    }

    public static synchronized HealingReport getInstance() {
        if (instance == null) {
            instance = new HealingReport();
        }
        return instance;
    }

    /**
     * Record a healing attempt
     */
    public void recordHealingAttempt(String elementName, By locator, boolean success) {
        HealingAttempt attempt = new HealingAttempt(
            elementName,
            locator.toString(),
            success,
            LocalDateTime.now()
        );
        
        healingAttempts.add(attempt);
        
        // Update statistics
        HealingStats stats = elementStats.getOrDefault(elementName, new HealingStats(elementName));
        if (success) {
            stats.incrementSuccessful();
        } else {
            stats.incrementFailed();
        }
        elementStats.put(elementName, stats);
        
        logger.debug("Recorded healing attempt for '{}': {}", elementName, success ? "SUCCESS" : "FAILED");
    }

    /**
     * Record a complete healing failure
     */
    public void recordHealingFailure(String elementName, By originalLocator) {
        HealingAttempt attempt = new HealingAttempt(
            elementName,
            originalLocator.toString(),
            false,
            LocalDateTime.now()
        );
        attempt.setCompleteFailure(true);
        
        healingAttempts.add(attempt);
        
        HealingStats stats = elementStats.getOrDefault(elementName, new HealingStats(elementName));
        stats.incrementCompleteFailures();
        elementStats.put(elementName, stats);
        
        logger.error("Complete healing failure recorded for '{}'", elementName);
    }

    /**
     * Generate comprehensive healing report
     */
    public String generateReport() {
        StringBuilder report = new StringBuilder();
        
        report.append("=" .repeat(80)).append("\n");
        report.append("                    SELF-HEALING LOCATOR REPORT\n");
        report.append("=" .repeat(80)).append("\n\n");
        
        // Overall statistics
        report.append("OVERALL STATISTICS\n");
        report.append("-" .repeat(80)).append("\n");
        
        int totalAttempts = healingAttempts.size();
        long successfulAttempts = healingAttempts.stream().filter(HealingAttempt::isSuccess).count();
        long failedAttempts = totalAttempts - successfulAttempts;
        
        double successRate = totalAttempts > 0 ? (successfulAttempts * 100.0 / totalAttempts) : 0;
        
        report.append(String.format("Total Healing Attempts: %d\n", totalAttempts));
        report.append(String.format("Successful Healings:    %d\n", successfulAttempts));
        report.append(String.format("Failed Healings:        %d\n", failedAttempts));
        report.append(String.format("Success Rate:           %.2f%%\n\n", successRate));
        
        // Per-element statistics
        if (!elementStats.isEmpty()) {
            report.append("PER-ELEMENT STATISTICS\n");
            report.append("-" .repeat(80)).append("\n");
            
            elementStats.values().stream()
                .sorted(Comparator.comparing(HealingStats::getElementName))
                .forEach(stats -> {
                    report.append(String.format("\nElement: %s\n", stats.getElementName()));
                    report.append(String.format("  Successful Healings:    %d\n", stats.getSuccessfulHealings()));
                    report.append(String.format("  Failed Attempts:        %d\n", stats.getFailedAttempts()));
                    report.append(String.format("  Complete Failures:      %d\n", stats.getCompleteFailures()));
                    report.append(String.format("  Success Rate:           %.2f%%\n", stats.getSuccessRate()));
                });
        }
        
        // Recent healing attempts
        if (!healingAttempts.isEmpty()) {
            report.append("\n\nRECENT HEALING ATTEMPTS (Last 10)\n");
            report.append("-" .repeat(80)).append("\n");
            
            int start = Math.max(0, healingAttempts.size() - 10);
            healingAttempts.subList(start, healingAttempts.size())
                .forEach(attempt -> {
                    report.append(String.format("\n[%s] %s\n", 
                        attempt.getTimestamp().format(formatter),
                        attempt.getElementName()));
                    report.append(String.format("  Locator: %s\n", attempt.getLocator()));
                    report.append(String.format("  Result:  %s\n", 
                        attempt.isSuccess() ? "✓ SUCCESS" : "✗ FAILED"));
                    if (attempt.isCompleteFailure()) {
                        report.append("  Note:    Complete healing failure - element not found\n");
                    }
                });
        }
        
        report.append("\n").append("=" .repeat(80)).append("\n");
        
        return report.toString();
    }

    /**
     * Get healing statistics as a map
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        int totalAttempts = healingAttempts.size();
        long successfulAttempts = healingAttempts.stream().filter(HealingAttempt::isSuccess).count();
        
        stats.put("totalAttempts", totalAttempts);
        stats.put("successfulAttempts", successfulAttempts);
        stats.put("failedAttempts", totalAttempts - successfulAttempts);
        stats.put("successRate", totalAttempts > 0 ? (successfulAttempts * 100.0 / totalAttempts) : 0);
        stats.put("elementsTracked", elementStats.size());
        
        return stats;
    }

    /**
     * Get elements that required healing
     */
    public List<String> getElementsRequiringHealing() {
        return new ArrayList<>(elementStats.keySet());
    }

    /**
     * Get elements with failed healing
     */
    public List<String> getElementsWithFailedHealing() {
        return elementStats.values().stream()
            .filter(stats -> stats.getCompleteFailures() > 0)
            .map(HealingStats::getElementName)
            .toList();
    }

    /**
     * Clear all healing records
     */
    public void clear() {
        healingAttempts.clear();
        elementStats.clear();
        logger.info("Healing report cleared");
    }

    /**
     * Save report to file
     */
    public void saveReportToFile(String filename) {
        try (java.io.PrintWriter writer = new java.io.PrintWriter(filename)) {
            writer.println(generateReport());
            logger.info("Healing report saved to: {}", filename);
        } catch (Exception e) {
            logger.error("Failed to save healing report to file", e);
        }
    }

    /**
     * Inner class representing a healing attempt
     */
    private static class HealingAttempt {
        private String elementName;
        private String locator;
        private boolean success;
        private LocalDateTime timestamp;
        private boolean completeFailure;

        public HealingAttempt(String elementName, String locator, boolean success, LocalDateTime timestamp) {
            this.elementName = elementName;
            this.locator = locator;
            this.success = success;
            this.timestamp = timestamp;
            this.completeFailure = false;
        }

        public String getElementName() { return elementName; }
        public String getLocator() { return locator; }
        public boolean isSuccess() { return success; }
        public LocalDateTime getTimestamp() { return timestamp; }
        public boolean isCompleteFailure() { return completeFailure; }
        public void setCompleteFailure(boolean completeFailure) { this.completeFailure = completeFailure; }
    }

    /**
     * Inner class for per-element healing statistics
     */
    private static class HealingStats {
        private String elementName;
        private int successfulHealings;
        private int failedAttempts;
        private int completeFailures;

        public HealingStats(String elementName) {
            this.elementName = elementName;
            this.successfulHealings = 0;
            this.failedAttempts = 0;
            this.completeFailures = 0;
        }

        public void incrementSuccessful() { successfulHealings++; }
        public void incrementFailed() { failedAttempts++; }
        public void incrementCompleteFailures() { completeFailures++; }

        public String getElementName() { return elementName; }
        public int getSuccessfulHealings() { return successfulHealings; }
        public int getFailedAttempts() { return failedAttempts; }
        public int getCompleteFailures() { return completeFailures; }

        public double getSuccessRate() {
            int total = successfulHealings + failedAttempts;
            return total > 0 ? (successfulHealings * 100.0 / total) : 0;
        }
    }
}
