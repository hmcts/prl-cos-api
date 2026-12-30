package uk.gov.hmcts.reform.prl.utils;

public class LogSanitiser {
    private static final int MAX_LENGTH = 2000;

    private LogSanitiser() {
    }

    public static String sanitise(String input) {
        if (input == null) {
            return null;
        }

        String sanitised = input
            .replaceAll("[\\r\\n\\u0085\\u2028\\u2029]", " ")
            .replaceAll("\\p{Cc}", "");

        if (sanitised.length() > MAX_LENGTH) {
            sanitised = sanitised.substring(0, MAX_LENGTH)
                + "...[truncated]";
        }

        return sanitised;
    }
}
