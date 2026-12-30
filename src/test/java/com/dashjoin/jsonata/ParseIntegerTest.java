package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static java.util.Arrays.asList;
import static java.util.Map.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
}
