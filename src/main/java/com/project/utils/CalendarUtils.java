package com.project.utils;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Date and time utility methods for test data generation and assertions.
 */
public final class CalendarUtils {

    public static final String DEFAULT_DATE_FORMAT      = "MM/dd/yyyy";
    public static final String DEFAULT_DATETIME_FORMAT  = "MM/dd/yyyy HH:mm:ss";
    public static final String ISO_DATE_FORMAT           = "yyyy-MM-dd";
    public static final String ISO_DATETIME_FORMAT       = "yyyy-MM-dd'T'HH:mm:ss";
    public static final String TIMESTAMP_FORMAT          = "yyyyMMdd_HHmmss";

    private CalendarUtils() {}

    public static String getCurrentDate() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT));
    }

    public static String getCurrentDateTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(DEFAULT_DATETIME_FORMAT));
    }

    public static String getTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(TIMESTAMP_FORMAT));
    }

    public static String formatDate(LocalDate date, String pattern) {
        return date.format(DateTimeFormatter.ofPattern(pattern));
    }

    public static LocalDate parseDate(String dateStr, String pattern) {
        return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern(pattern));
    }

    public static String getFutureDate(int daysFromNow) {
        return LocalDate.now().plusDays(daysFromNow)
            .format(DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT));
    }

    public static String getPastDate(int daysAgo) {
        return LocalDate.now().minusDays(daysAgo)
            .format(DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT));
    }

    public static long daysBetween(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end);
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public static String getNextBusinessDay() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (isWeekend(date)) date = date.plusDays(1);
        return formatDate(date, DEFAULT_DATE_FORMAT);
    }

    public static long epochMillis() {
        return Instant.now().toEpochMilli();
    }
}
