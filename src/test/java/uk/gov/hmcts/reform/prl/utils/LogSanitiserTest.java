package uk.gov.hmcts.reform.prl.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogSanitiserTest {

    @Test
    void shouldReturnNullWhenInputIsNull() {
        assertNull(LogSanitiser.sanitise(null));
    }

    @Test
    void shouldReplaceLineSeparatorsWithSpaces() {
        String input = "line1\nline2\rline3\u0085line4\u2028line5\u2029line6";

        String result = LogSanitiser.sanitise(input);

        assertEquals("line1 line2 line3 line4 line5 line6", result);
    }

    @Test
    void shouldRemoveOtherControlCharacters() {
        String input = "ab\u0000cd\u0007ef\tgh";
        // \u0000 and \u0007 removed, tab also removed by \\p{Cc}
        String result = LogSanitiser.sanitise(input);

        assertEquals("abcdefgh", result);
    }

    @Test
    void shouldNotTruncateWhenLengthIsExactlyMaxLength() {
        String input = "a".repeat(2000);

        String result = LogSanitiser.sanitise(input);

        assertEquals(2000, result.length());
        assertEquals(input, result);
    }

    @Test
    void shouldTruncateAndAppendSuffixWhenLengthExceedsMaxLength() {
        String input = "a".repeat(2001);

        String result = LogSanitiser.sanitise(input);

        assertTrue(result.startsWith("a".repeat(2000)));
        assertTrue(result.endsWith("...[truncated]"));
        assertEquals(2014, result.length()); // 2000 + 14-char suffix
    }

    @Test
    void shouldApplySanitizationBeforeTruncation() {
        String input = "a".repeat(1999) + "\n" + "b".repeat(10);
        // newline becomes single space, then exceeds max and should truncate
        String result = LogSanitiser.sanitise(input);

        assertTrue(result.endsWith("...[truncated]"));
        assertTrue(result.contains(" "));
    }
}
