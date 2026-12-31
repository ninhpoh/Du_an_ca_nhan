package com.backend.ai.client;

import com.backend.ai.dto.AiActivitySuggestionContext;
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
    static final String SUGGEST_SYSTEM_TEMPLATE_PATH = "prompts/suggest-activities-system-v1.txt";
    static final String SUGGEST_USER_TEMPLATE_PATH = "prompts/suggest-activities-user-v1.txt";
    public static final List<String> DEFAULT_BALANCED_INTERESTS = List.of(
            "tham quan",
            "ẩm thực địa phương",
            "văn hóa"
    );
    private static final String DEFAULT_INTERESTS_TEXT = String.join(", ", DEFAULT_BALANCED_INTERESTS);
    private static final int MAX_NOTES_LENGTH = 1000;
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{(\\w+)\\}\\}");
    private static final Pattern DELIMITER_TAG_PATTERN = Pattern.compile(
            "</?\\s*(?:user_notes|trip_context)\\s*>",
            Pattern.CASE_INSENSITIVE
    );

    private final String systemTemplate;
    private final String userTemplate;
    private final String suggestSystemTemplate;
    private final String suggestUserTemplate;

    @Autowired
    public PromptTemplateLoader() {
        this.systemTemplate = readResource(SYSTEM_TEMPLATE_PATH);
        this.userTemplate = readResource(USER_TEMPLATE_PATH);
        this.suggestSystemTemplate = readResource(SUGGEST_SYSTEM_TEMPLATE_PATH);
        this.suggestUserTemplate = readResource(SUGGEST_USER_TEMPLATE_PATH);
    }

    public PromptTemplateLoader(String systemTemplate, String userTemplate) {
        this(systemTemplate, userTemplate, "", "");
    }

    public PromptTemplateLoader(
            String systemTemplate,
            String userTemplate,
            String suggestSystemTemplate,
            String suggestUserTemplate
    ) {
        this.systemTemplate = systemTemplate;
        this.userTemplate = userTemplate;
        this.suggestSystemTemplate = suggestSystemTemplate;
        this.suggestUserTemplate = suggestUserTemplate;
    }

    public String systemPrompt() {
        return systemTemplate;
    }

    public String userPrompt(AiTripContext context) {
        Map<String, String> values = baseTripValues(context, context.additionalNotes());
        return renderTemplate(userTemplate, values);
    }

    public String suggestActivitiesSystemPrompt() {
        return suggestSystemTemplate;
    }

    public String suggestActivitiesUserPrompt(AiActivitySuggestionContext context) {
        AiTripContext trip = context.tripContext();
        Map<String, String> values = new java.util.HashMap<>(baseTripValues(trip, context.additionalNotes()));
        values.put("dayNumber", String.valueOf(context.dayNumber() == null ? 1 : context.dayNumber()));
        values.put("dayDate", formatDate(context.dayDate()));
        values.put("remainingBudget", context.remainingBudget() == null
                ? "0"
                : context.remainingBudget().toPlainString());
        values.put("preferredPeriod", safeText(context.preferredPeriod(), "LINH HOẠT"));
        values.put("existingActivities", formatExistingActivities(context.existingActivities()));
        return renderTemplate(suggestUserTemplate, values);
    }

    private Map<String, String> baseTripValues(AiTripContext context, String notes) {
        return Map.ofEntries(
                Map.entry("destinationName", safeText(context.destinationName(), "Không xác định")),
                Map.entry("startDate", formatDate(context.startDate())),
                Map.entry("endDate", formatDate(context.endDate())),
                Map.entry("budget", context.budget() == null
                        ? "0"
                        : context.budget().toPlainString()),
                Map.entry("currency", safeText(context.currency(), "VND")),
                Map.entry("numberOfPeople", String.valueOf(
                        context.numberOfPeople() == null ? 1 : context.numberOfPeople())),
                Map.entry("travelStyle", safeText(context.travelStyle(), "Cân bằng")),
                Map.entry("interests", formatInterests(context.interests())),
                Map.entry("hardBudget", context.hardBudget() ? "true" : "false"),
                Map.entry("timezone", safeText(context.timezone(), "Asia/Ho_Chi_Minh")),
                Map.entry("additionalNotes", sanitizeNotes(notes))
        );
    }

    private static String renderTemplate(String template, Map<String, String> values) {
        // Single-pass replacement ensures untrusted placeholder-like text cannot expand other fields.
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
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
            return DEFAULT_INTERESTS_TEXT;
        }
        String joined = interests.stream()
                .map(item -> safeText(item, ""))
                .filter(item -> !item.isEmpty())
                .collect(Collectors.joining(", "));
        return joined.isEmpty() ? DEFAULT_INTERESTS_TEXT : joined;
    }

    private static String formatExistingActivities(
            List<AiActivitySuggestionContext.ExistingActivitySlot> slots
    ) {
        if (slots == null || slots.isEmpty()) {
            return "Chưa có hoạt động nào";
        }
        return slots.stream()
                .filter(slot -> slot != null && slot.startTime() != null && slot.endTime() != null)
                .map(slot -> safeText(slot.title(), "Hoạt động")
                        + " (" + slot.startTime() + "-" + slot.endTime() + ")")
                .collect(Collectors.joining("; "));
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
