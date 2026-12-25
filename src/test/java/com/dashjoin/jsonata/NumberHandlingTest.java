package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * $number accepts the strings of jsonata-js and $formatNumber rounds like jsonata-js
 */
public class NumberHandlingTest {

    static void assertNumber(double expected, String s) {
        assertEquals(expected, ((Number) jsonata("$number('" + s + "')").evaluate(null)).doubleValue(), s);
    }

    static void assertFormat(String expected, String number, String picture) {
        assertEquals(expected, jsonata("$formatNumber(" + number + ",'" + picture + "')").evaluate(null), number + " " + picture);
    }

    @Test
    public void validNumbers() {
        assertNumber(7, "007");
        assertNumber(-7.5, "-007.50");
        assertNumber(100000, "1e+5");
        assertNumber(31, "0x1f");
        assertNumber(31, "0X1F");
        assertNumber(5, "0b101");
        assertNumber(5, "0B101");
        assertNumber(15, "0o17");
        assertNumber(15, "0O17");
        assertNumber(295147905179352830000d, "0xFFFFFFFFFFFFFFFFF");
    }

    @Test
    public void invalidNumbers() {
        // accepted by Double.valueOf, but not by jsonata-js
        for (String s : new String[] { "1d", "1f", "1.", ".5", "+5", " 12 ", "12 ", "Infinity", "NaN", "1e400" }) {
            JException e = assertThrows(JException.class, () -> jsonata("$number('" + s + "')").evaluate(null), s);
            assertEquals("D3030", e.getError(), s);
        }
    }

    @Test
    public void formatNumberRoundsDecimalValue() {
        // half to even, based on the decimal and not on the binary value (2.675 is 2.67499...)
        assertFormat("2.68", "2.675", "0.00");
        assertFormat("-2.68", "-2.675", "0.00");
        assertFormat("1.00", "1.005", "0.00");
        assertFormat("1.12", "1.115", "0.00");
        assertFormat("0.28", "0.285", "0.00");
        assertFormat("2", "2.5", "0");
        assertFormat("1.4", "1.45", "0.#");
        assertFormat("-0.00", "-0.001", "0.00");
        assertFormat("(2.68)", "-2.675", "0.00;(0.00)");
    }

    @Test
    public void formatNumberPercent() {
        assertFormat("14%", "0.14", "01%");
        assertFormat("14.0%", "0.14", "0.0%");
        assertFormat("2675\u2030", "2.675", "0\u2030");
        assertFormat("28.5%", "0.285", "0.0%");
    }
}
