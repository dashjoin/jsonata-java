package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Errors that used to be raw Java exceptions. The codes and texts are the ones of jsonata-js.
 */
public class ErrorCodeTest {

    static JException assertError(String code, String expr) {
        JException e = assertThrows(JException.class, () -> jsonata(expr).evaluate(null), expr);
        assertEquals(code, e.getError(), expr);
        return e;
    }

    @Test
    public void number() {
        for (String s : new String[] { "abc", "", "  ", "12L", "0x", "0xZZ" })
            assertError("D3030", "$number('" + s + "')");
        JException e = assertError("D3030", "$map(['1','abc'],$number)");
        assertEquals("Unable to cast value to a number: \"abc\"", e.getMessage());
        assertInstanceOf(NumberFormatException.class, e.getCause());
    }

    @Test
    public void toMillis() {
        for (String s : new String[] { "", "abc", "18-01-02", "-2018", "2018-01-02 03:04:05", "Jan 2 2018" })
            assertError("D3110", "$toMillis('" + s + "')");
        assertEquals("The argument of the toMillis function must be an ISO 8601 formatted timestamp. Given \"abc\"",
            assertError("D3110", "$toMillis('abc')").getMessage());
        assertError("D3136", "$toMillis('23 march 2018','[D] [MNn] [Y]')");
    }

    @Test
    public void dateTimePicture() {
        assertError("D3130", "$fromMillis(0,'[do]')");
        assertEquals("Unknown component specifier \"Q\" in date/time picture string",
            assertError("D3132", "$fromMillis(0,'[Q]')").getMessage());
        assertError("D3133", "$fromMillis(0,'[YN]')");
        assertError("D3134", "$fromMillis(0,'[ZZ]')");
        assertError("D3135", "$fromMillis(0,'[Y')");
        assertError("D3135", "$fromMillis(0,'[')");
        assertError("D3132", "$fromMillis(0,'[]')");
        assertEquals("5", jsonata("$formatInteger(5,'0;')").evaluate(null));
    }

    @Test
    public void integerPicture() {
        assertEquals("Formatting or parsing an integer as a sequence starting with \"#\" is not supported by this implementation",
            assertError("D3130", "$formatInteger(5,'#')").getMessage());
        assertError("D3130", "$formatInteger(5,'')");
        assertError("D3130", "$parseInteger('5','#')");
        assertError("D3131", "$formatInteger(5,'0\u0660')");
    }

    @Test
    public void formatNumber() {
        assertError("D3089", "$formatNumber(1,'0,,0')");
        assertError("D3092", "$formatNumber(1,'0e0%')");
        assertEquals("1,234.50", jsonata("$formatNumber(1234.5,'#,##0.00')").evaluate(null));
    }

    @Test
    public void undefinedArguments() {
        assertError("D3061", "$power(2,missing)");
        assertNull(jsonata("$power(missing,2)").evaluate(null));
        assertEquals("$assert() statement failed", assertError("D3141", "$assert(missing)").getMessage());
        assertEquals("m", assertError("D3141", "$assert(missing,'m')").getMessage());
        assertNull(jsonata("$assert(true)").evaluate(null));
    }

    @Test
    public void signature() {
        assertError("S0401", "function($a)<n<n>:n>{1}");
        assertError("S0402", "function($a)<(n<n>):n>{1}");
    }
}
