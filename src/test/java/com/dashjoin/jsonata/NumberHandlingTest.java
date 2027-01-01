package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;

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
    public void formatBaseRoundsTheRadix() {
        // half to even, like the value
        assertEquals("101", jsonata("$formatBase(5, 1.5)").evaluate(null));
        assertEquals("101", jsonata("$formatBase(5, 2.5)").evaluate(null));
        assertEquals("11", jsonata("$formatBase(5, 3.5)").evaluate(null));
        assertEquals("zz", jsonata("$formatBase(1295, 35.5)").evaluate(null));
        assertEquals("zz", jsonata("$formatBase(1295, 36.5)").evaluate(null));
        for (String radix : new String[] { "1.4", "36.6" }) {
            JException e = assertThrows(JException.class, () -> jsonata("$formatBase(5, " + radix + ")").evaluate(null), radix);
            assertEquals("D3100", e.getError(), radix);
        }
        for (double radix : new double[] { Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN }) {
            JException e = assertThrows(JException.class,
                () -> jsonata("$formatBase(5, radix)").evaluate(Map.of("radix", radix)), "" + radix);
            assertEquals("D3100", e.getError(), "" + radix);
        }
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

    static Object range(String expr, Object n) {
        return jsonata(expr).evaluate(Map.of("n", n));
    }

    static void assertRangeError(String code, String expr, Object n) {
        assertEquals(code, assertThrows(JException.class, () -> range(expr, n), expr + " " + n).getError(), expr + " " + n);
    }

    @Test
    public void rangeAcceptsWholeNumbersOfAnyType() {
        for (Object n : new Object[] { 3, 3L, 3.0, 3f, (short) 3, (byte) 3, new BigDecimal("3.0"), BigInteger.valueOf(3) }) {
            assertEquals(List.of(1, 2, 3), range("[1..n]", n), n.getClass().getName());
            assertEquals(List.of(3, 4), range("[n..4]", n), n.getClass().getName());
        }
        // custom functions
        Jsonata expr = jsonata("[1..$f()]");
        expr.registerFunction("f", () -> 3.0);
        assertEquals(List.of(1, 2, 3), expr.evaluate(null));
    }

    @Test
    public void rangeRejectsOtherValues() {
        for (Object n : new Object[] { 1.5, 1.5f, new BigDecimal("1.5"), Double.NaN, Double.POSITIVE_INFINITY, "3", true }) {
            assertRangeError("T2004", "[1..n]", n);
            assertRangeError("T2003", "[n..4]", n);
        }
    }

    @Test
    public void rangeWithLargeNumbers() {
        assertRangeError("D2014", "[1..n]", 1e20);
        assertRangeError("D2014", "[1..n]", BigInteger.ONE.shiftLeft(64));
        assertRangeError("D2014", "[n..1]", -1e20);
        assertRangeError("D2014", "[-n..n]", 9e18);
        assertRangeError("D2014", "[-n..n]", 1e20);
        assertEquals(List.of(), range("[n..4]", 1e300));
    }
}
