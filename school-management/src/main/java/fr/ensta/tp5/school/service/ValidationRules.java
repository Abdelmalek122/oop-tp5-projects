package fr.ensta.tp5.school.service;

import java.util.regex.Pattern;

/** Shared field patterns so students, teachers and grades are checked the same way. */
final class ValidationRules {

    static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{2,12}");
    static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$");
    static final Pattern PERSON_NAME = Pattern.compile("^(?=.*\\p{L})[\\p{L} \\-']{2,40}$");
    static final Pattern PHONE = Pattern.compile("^\\+?\\d[\\d .\\-]*\\d$");

    static final String EMAIL_MESSAGE = "Enter a valid email address, for example name@example.com.";

    private ValidationRules() {
    }

    static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    static boolean isValidEmail(String email) {
        return EMAIL.matcher(email).matches();
    }

    static int digitCount(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '0' && c <= '9') {
                count++;
            }
        }
        return count;
    }
}
