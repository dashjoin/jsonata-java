package com.dashjoin.jsonata;

import java.math.BigInteger;
import static com.dashjoin.jsonata.Jsonata.jsonata;
import static java.util.Arrays.asList;
import static java.util.Map.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.dashjoin.jsonata.utils.DateTimeUtils;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

public class ParseIntegerTest {

    @Test
    public void parseIntegerNoError() {
        Jsonata expr = jsonata("$parseInteger('xyz','000')");
        var res = expr.evaluate(null);
        assertEquals(res, null);
    }
    
    @Disabled
    @Test
    public void parseIntegerError() {
        // The following test throws an error in the jsonata-js reference,
        // but DecimalFormat allows this format (plan is not to fix):
        assertThrows(Exception.class, () -> {
            Jsonata expr = jsonata("$parseInteger('000','xyz')");
            var res = expr.evaluate(null);
            assertEquals(res, null);
        } );
    }

    @Test
    public void parseIntegerGroupingSeparators() {
        String[][] cases = {
            {"1.234", "#.##0", "1234"},
            {"1,234", "#,##0", "1234"},
            {"1 234", "# ##0", "1234"},
            {"1:234", "#:##0", "1234"},
            {"1*234", "#*##0", "1234"},
            {"1,234,567", "#,##0", "1234567"},
            {"1.234.567", "#.##0", "1234567"},
            {"-1.234", "#.##0", "-1234"},
            {"12.34.5", "0.00.0", "12345"},
            {"1.234th", "#.##0;o", "1234"},
            {"12th", "0;o", "12"},
            {"1\ud83d\ude00234", "#\ud83d\ude00##0", "1234"},
            {"\u0661\u066c\u0662\u0663\u0664", "#\u066c##\u0660", "1234"},
            {"42", "\u0660", "42"}};
        for (String[] c : cases) {
            Object res = jsonata("$parseInteger(\"" + c[0] + "\", \"" + c[1] + "\")").evaluate(null);
            assertEquals(Long.parseLong(c[2]), ((Number) res).longValue(), c[1]);
        }
    }

    @Test
    public void parseIntegerWordsAndLetters() {
        Object[][] cases = {
            {"twenty-one", "w", 21d},
            {"Twenty-One", "w", 21d},
            {"TWENTY-ONE", "W", 21d},
            {"one thousand, two hundred and three", "w", 1203d},
            {"three billion trillion", "w", 3e21},
            {"AB", "A", 28d},
            {"ZZZZZZZ", "A", 8353082582d},
            {"zzzzzzz", "a", 8353082582d}};
        for (Object[] c : cases) {
            Object res = jsonata("$parseInteger('" + c[0] + "', '" + c[1] + "')").evaluate(null);
            assertEquals((double) c[2], ((Number) res).doubleValue(), (String) c[0]);
        }
    }

    @Test
    public void formatIntegerSeparatorsAndRoman() {
        String[][] cases = {
            {"12", "##,##,##0", "12"},
            {"123", "##,##,##0", "123"},
            {"12345", "##,##,##0", "12,345"},
            {"1234567", "##,##,##0", "12,34,567"},
            {"-123", "##,##,##0", "-123"},
            {"1994", "I", "MCMXCIV"},
            {"10000001", "I", "10000001"},
            {"-2000000000", "i", "-2000000000"}};
        for (String[] c : cases) {
            assertEquals(c[2], jsonata("$formatInteger(" + c[0] + ", '" + c[1] + "')").evaluate(null), c[0]);
        }
        assertEquals(10000, jsonata("$length($formatInteger(10000000, 'I'))").evaluate(null));
    }

    @Test
    public void parseIntegerSignsAndModifiers() {
        Object[][] cases = {
            {"+12", "0", 12d},
            {" 12", "0", 12d},
            {" -12", "0", -12d},
            {" +1,234", "#,##0", 1234d},
            {"twenty-first", "w;o", 21d},
            {"twenty-first", "w;o(-er)", 21d},
            {"AB", "A;o(-er)", 28d},
            {"XII", "I;o(-er)", 12d},
            {"12th", "0;o(-en)", 12d},
            {"1,234", "#,##0;c", 1234d}};
        for (Object[] c : cases) {
            Object res = jsonata("$parseInteger('" + c[0] + "', '" + c[1] + "')").evaluate(null);
            assertEquals((double) c[2], ((Number) res).doubleValue(), c[0] + " " + c[1]);
        }
        assertEquals(null, jsonata("$parseInteger('+-12', '0')").evaluate(null));
    }

    @Test
    public void formatIntegerBeyondLong() {
        String[][] cases = {
            {"1e19", "0", "10000000000000000000"},
            {"-1e19", "0", "-10000000000000000000"},
            {"1.5e20", "#,##0", "150,000,000,000,000,000,000"},
            {"1e21", "w", "one billion trillion"},
            {"1e21", "w;o", "one billion trillionth"},
            {"1e19", "A", "CZTMZYGCWNYOQK"},
            {"1e19", "I", "10000000000000000000"}};
        for (String[] c : cases) {
            assertEquals(c[2], jsonata("$formatInteger(" + c[0] + ", '" + c[1] + "')").evaluate(null), c[0] + " " + c[1]);
        }
    }

    @Test
    public void formatIntegerExactLong() {
        for (long value : new long[] {Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE - 1, Long.MIN_VALUE + 1,
            9007199254740993L, -9007199254740993L, 0}) {
            assertEquals("" + value, jsonata("$formatInteger(x, '0')").evaluate(of("x", value)));
        }
    }

    @Test
    public void formatIntegerBeyondDouble() {
        BigInteger big = BigInteger.TEN.pow(400);
        assertEquals("1" + "0".repeat(400), jsonata("$formatInteger(x, '0')").evaluate(of("x", big)));
        assertEquals("-1" + "0".repeat(400), jsonata("$formatInteger(x, '0')").evaluate(of("x", big.negate())));
        String letters = (String) jsonata("$formatInteger(x, 'A')").evaluate(of("x", big));
        BigInteger value = BigInteger.ZERO;
        for (char c : letters.toCharArray()) {
            value = value.multiply(BigInteger.valueOf(26)).add(BigInteger.valueOf(c - 'A' + 1));
        }
        assertEquals(big, value);
        assertEquals(letters.toLowerCase(), jsonata("$formatInteger(x, 'a')").evaluate(of("x", big)));
    }

    @Test
    public void publicConversions() {
        // these are part of the public API, with their original types
        long words = DateTimeUtils.wordsToLong("nine trillion, seven hundred and one");
        assertEquals(9000000000701L, words);
        int letters = DateTimeUtils.lettersToDecimal("zz", 'a');
        assertEquals(702, letters);
        assertEquals(1e12, DateTimeUtils.wordsToDouble("one trillion"));
        assertEquals(702d, DateTimeUtils.lettersToDouble("ZZ", 'A'));
    }
}
