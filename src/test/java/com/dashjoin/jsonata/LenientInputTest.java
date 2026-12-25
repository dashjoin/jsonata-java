package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Input which is not in the canonical format, but accepted by jsonata-js
 */
public class LenientInputTest {

    static void assertDate(String iso, String timestamp) {
        assertEquals(iso, jsonata("$fromMillis($toMillis(s))").evaluate(Map.of("s", timestamp)), timestamp);
    }

    static void assertBase64(String expected, String encoded) {
        assertEquals(expected, jsonata("$base64decode(s)").evaluate(Map.of("s", encoded)), encoded);
    }

    @Test
    public void toMillisPartialDate() {
        assertDate("2018-01-01T00:00:00.000Z", "2018");
        assertDate("2018-01-01T00:00:00.000Z", "2018-01");
        assertDate("2018-12-01T00:00:00.000Z", "2018-12");
        assertDate("2018-12-24T00:00:00.000Z", "2018-12-24");
        assertDate("2018-12-01T03:04:05.000Z", "2018-12T03:04:05Z");
        assertDate("2018-01-01T02:04:05.000Z", "2018T03:04:05+0100");
        assertDate("0001-01-01T00:00:00.000Z", "0001");
    }

    @Test
    public void toMillisInvalid() {
        // jsonata-js returns NaN for 2018-20 and D3110 for the others
        for (String s : new String[] { "2018-1", "2018-20", "2018T03:04", "2018-01T03:04", "2018-01 " }) {
            JException e = assertThrows(JException.class, () -> jsonata("$toMillis(s)").evaluate(Map.of("s", s)), s);
            assertEquals("D3110", e.getError());
            assertEquals(s, e.getCurrent()); // the original value
        }
    }

    @Test
    public void base64() {
        assertBase64("hello", "aGVsbG8=");
        assertBase64("hello", "aGVsbG8");
        assertBase64("hello", "aGVs bG8=");
        assertBase64("hello", " aGVs\r\nbG8=\r\n");
        assertBase64("hello", "aGVs!bG8=");
        assertBase64("h", "aG=VsbG8=");
        assertBase64("???", "Pz8_");
        assertBase64("", "a");
        assertBase64("", "");
    }

    @Test
    public void base64Utf8() {
        // Java decodes UTF-8, jsonata-js returns the single bytes
        assertBase64("\u00e4\u00f6\u00fc", "w6TD tsO8");
    }
}
