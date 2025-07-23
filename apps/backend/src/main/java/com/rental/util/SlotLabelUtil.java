package com.rental.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility to parse a slot label like "09:00 - 11:00" or "09:00 am - 11:00 pm"
 */
public final class SlotLabelUtil {

    private SlotLabelUtil() {}

    private static final Pattern SLOT_LABEL_PATTERN =
            Pattern.compile("(\\d{2}:\\d{2})\\s*(?:am|pm)?\\s*-\\s*(\\d{2}:\\d{2})\\s*(?:am|pm)?",
                    Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter TIME_FORMATTER_HHMM = DateTimeFormatter.ofPattern("HH:mm");

    public static LocalTime[] parseSlotLabel(String slotLabel) {
        if (slotLabel == null || slotLabel.isBlank()) {
            throw new IllegalArgumentException("Slot label must not be blank.");
        }
        Matcher matcher = SLOT_LABEL_PATTERN.matcher(slotLabel.trim());
        if (matcher.matches() && matcher.groupCount() == 2) {
            try {
                LocalTime startTime = LocalTime.parse(matcher.group(1), TIME_FORMATTER_HHMM);
                LocalTime endTime   = LocalTime.parse(matcher.group(2), TIME_FORMATTER_HHMM);
                return new LocalTime[]{startTime, endTime};
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Could not parse times from slot label: " + slotLabel, e);
            }
        }
        throw new IllegalArgumentException("Slot label does not match expected format 'HH:MM - HH:MM': " + slotLabel);
    }
}
