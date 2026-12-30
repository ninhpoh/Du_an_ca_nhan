package com.backend.ai.client;

import com.backend.ai.dto.AiTripContext;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Loads versioned prompt templates from classpath files. The system instruction
 * and the untrusted user request are always kept as separate parts so user text
 * cannot override the system rules.
 */
@Component
public class PromptTemplateLoader {

    static final String SYSTEM_TEMPLATE_PATH = "prompts/itinerary-system-v1.txt";
    static final String USER_TEMPLATE_PATH = "prompts/itinerary-user-v1.txt";
    private static final int MAX_NOTES_LENGTH = 1000;
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{(\\w+)\\}\\}");
    private static final Pattern DELIMITER_TAG_PATTERN = Pattern.compile(
            "</?\\s*(?:user_notes|trip_context)\\s*>",
            Pattern.CASE_INSENSITIVE
    );

    private final String systemTemplate;
    private final String userTemplate;

    @Autowired
    public PromptTemplateLoader() {
        this.systemTemplate = readResource(SYSTEM_TEMPLATE_PATH);
        this.userTemplate = readResource(USER_TEMPLATE_PATH);
    }

    public PromptTemplateLoader(String systemTemplate, String userTemplate) {
        this.systemTemplate = systemTemplate;
        this.userTemplate = userTemplate;
    }

    public String systemPrompt() {
        return systemTemplate;
    }

    public String userPrompt(AiTripContext context) {
        Map<String, String> values = Map.ofEntries(
                Map.entry("destinationName", safeText(context.destinationName(), "Không xác định")),
                Map.entry("startDate", formatDate(context.startDate())),
                Map.entry("endDate", formatDate(context.endDate())),
                Map.entry("budget", context.budget() == null
                        ? "0"
                        : context.budget().toPlainString()),
                Map.entry("currency", safeText(context.currency(), "VND")),
                Map.entry("numberOfPeople", String.valueOf(
                        context.numberOfPeople() == null ? 1 : context.numberOfPeople())),
                Map.entry("travelStyle", safeText(context.travelStyle(), "Không có")),
                Map.entry("interests", formatInterests(context.interests())),
                Map.entry("hardBudget", context.hardBudget() ? "true" : "false"),
                Map.entry("timezone", safeText(context.timezone(), "Asia/Ho_Chi_Minh")),
                Map.entry("additionalNotes", sanitizeNotes(context.additionalNotes()))
        );
        // Single-pass replacement ensures untrusted placeholder-like text cannot expand other fields.
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(userTemplate);
        StringBuilder rendered = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String replacement = values.getOrDefault(key, matcher.group(0));
            matcher.appendReplacement(rendered, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(rendered);
        return rendered.toString();
    }

    private static String formatInterests(List<String> interests) {
        if (interests == null || interests.isEmpty()) {
            return "Không có";
        }
        String joined = interests.stream()
                .map(item -> safeText(item, ""))
                .filter(item -> !item.isEmpty())
                .collect(Collectors.joining(", "));
        return joined.isEmpty() ? "Không có" : joined;
    }

    // User notes are untrusted: remove control chars, neutralize prompt delimiters, trim and cap length.
    public static String sanitizeNotes(String notes) {
        if (notes == null) {
            return "";
        }
        String cleaned = notes.replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " ");
        cleaned = neutralizeDelimiters(cleaned).trim();
        if (cleaned.length() > MAX_NOTES_LENGTH) {
            return cleaned.substring(0, MAX_NOTES_LENGTH);
        }
        return cleaned;
    }

    private static String formatDate(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private static String safeText(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String cleaned = neutralizeDelimiters(value.replaceAll("\\p{Cntrl}", " ")).trim();
        return cleaned.isEmpty() ? fallback : cleaned;
    }

    private static String neutralizeDelimiters(String text) {
        String current = text;
        String next = DELIMITER_TAG_PATTERN.matcher(current).replaceAll("");
        // Repeat until fixed point so nested payloads like <</user_notes>user_notes> cannot re-form tags.
        while (!next.equals(current)) {
            current = next;
            next = DELIMITER_TAG_PATTERN.matcher(current).replaceAll("");
        }
        return next;
    }

    private static String readResource(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStream input = resource.getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Không đọc được prompt template: " + path, ex);
        }
    }
}
