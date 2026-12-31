package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Valid expressions that used to return a different result than jsonata-js without an error (#157).
 * Expected values are the results of jsonata-js, except for input with Java-only number types.
 */
public class WrongResultsTest {

    static Object eval(String expr) {
        return eval(expr, null);
    }

    static Object eval(String expr, Object data) {
        return jsonata(expr).evaluate(data);
    }

    static void assertNumber(double expected, String expr) {
        assertEquals(expected, ((Number)eval(expr)).doubleValue(), expr);
    }

    @Test
    public void prettifyEmptyObjects() {
        assertEquals("{}", eval("$string({}, true)"));
        assertEquals("{}", eval("$string({}, false)"));
        assertEquals("{\n  \"empty\": {}\n}", eval("$string({'empty': {}}, true)"));
    }

    @Test
    public void parseInteger() {
        assertNumber(12, "$parseInteger('12th','1;o')");
        assertNumber(1, "$parseInteger('1st','1;o')");
        assertNumber(21, "$parseInteger('21st','1;o')");
        assertNumber(1000, "$parseInteger('1,000th','#,##0;o')");
        assertNumber(12, "$parseInteger('12','1')");
        assertNumber(12, "$parseInteger('12.5','0')");
        assertNumber(12, "$parseInteger('twelfth','w;o')");
    }

    @Test
    public void regexValuesAreFunctions() {
        assertEquals("function", eval("$type(/a/)"));
        assertEquals("function", eval("$type(function($x){$x})"));
        assertEquals("function", eval("$type($sum)"));
        assertEquals("object", eval("$type({})"));
    }

    @Test
    public void stringifyRegexValues() {
        assertEquals("", eval("$string(/a/)"));
        assertEquals("", eval("$string($sum)"));
        assertEquals("[\"\",\"\",\"\",1,\"text\"]",
                eval("($r := /a/; $string([$r,$sum,function($x){$x},1,'text']))"));
        assertEquals("{\"matcher\":\"\",\"builtin\":\"\",\"lambda\":\"\",\"count\":1,\"text\":\"x\"}",
                eval("($r := /a/; $string({'matcher':$r,'builtin':$sum,'lambda':function($x){$x}," +
                        "'count':1,'text':'x'}))"));
    }

    @Test
    public void indexIsRoundedDown() {
        assertEquals(3, eval("[1,2,3][-0.5]"));
        assertEquals(2, eval("[1,2,3][-1.5]"));
        assertEquals(1, eval("[1,2,3][0.9]"));
        assertNull(eval("[1,2,3][-3.5]"));
        assertEquals(Arrays.asList(2, 3), eval("[1,2,3][[-0.5,-1.5]]"));
        // int overflow
        assertNull(eval("[1,2,3][4294967296]"));
        assertNull(eval("[1,2,3][$+4294967295]"));
    }

    @Test
    public void formatInteger() {
        assertEquals("-2", eval("$formatInteger(-1.5,'0')"));
        assertEquals("-1", eval("$formatInteger(-0.5,'0')"));
        assertEquals("1", eval("$formatInteger(1.9,'0')"));
        assertEquals("-3", eval("$formatInteger(-3,'0')"));
        assertEquals("pdulurh", eval("$formatInteger(5000000000,'a')"));
        assertEquals("9007199254740993", eval("$formatInteger(a,'0')", Map.of("a", 9007199254740993L)));
    }

    @Test
    public void equalityIgnoresNumberType() {
        for (Object one : new Object[] { 1, 1L, 1.0, 1f, BigDecimal.ONE, BigInteger.ONE }) {
            Map<String, Object> data = Map.of("a", List.of(one), "o", Map.of("x", List.of(one)));
            assertEquals(true, eval("a = [1]", data));
            assertEquals(false, eval("a != [1]", data));
            assertEquals(false, eval("a = [2]", data));
            assertEquals(false, eval("a = [1,1]", data));
            assertEquals(false, eval("a = ['1']", data));
            assertEquals(true, eval("o = {'x':[1]}", data));
            assertEquals(false, eval("o = {'y':[1]}", data));
            assertEquals(true, eval("1 in a", data));
        }
    }

    @Test
    public void distinct() {
        assertEquals(List.of(1), eval("$distinct(a)", Map.of("a", List.of(1, 1L, 1.0, BigDecimal.ONE, BigInteger.ONE))));
        assertEquals(List.of(List.of(1)), eval("$distinct(a)", Map.of("a", List.of(List.of(1), List.of(1L)))));
        assertEquals(Arrays.asList(1, "1", true, 2), eval("$distinct([1,'1',true,2,1,true])"));
        assertEquals(List.of(1), eval("$distinct([1,1])"));
        // large ids are not merged, even though double cannot tell them apart
        List<Object> ids = List.of(9007199254740992L, 9007199254740993L);
        assertEquals(ids, eval("$distinct(a)", Map.of("a", ids)));
        List<Object> big = List.of(new BigInteger("90071992547409920000"), new BigInteger("90071992547409920001"));
        assertEquals(big, eval("$distinct(a)", Map.of("a", big)));
    }

    @Test
    public void inComparesObjectsByIdentity() {
        assertEquals(false, eval("{'a':1} in [{'a':1}]"));
        assertEquals(false, eval("[1] in [[1]]"));
        assertEquals(true, eval("($x:={'a':1}; $x in [$x])"));
        assertEquals(true, eval("'a' in ['a','b']"));
        assertEquals(true, eval("null in [null]"));
    }

    @Test
    public void stringOnlyEscapesControlCharacters() {
        for (String s : new String[] { "10 \u20ac", "\u201cq\u201d \u2013 \u2026", "\u0085\u00a0", "\u2028", "\ud83d\ude00" })
            assertEquals("[\"" + s + "\"]", eval("$string([s])", Map.of("s", s)));
        assertEquals("[\"\\u0001\\n\\\"\\\\\"]", eval("$string([s])", Map.of("s", "\u0001\n\"\\")));
        assertEquals("[\"\\ud800x\"]", eval("$string([s])", Map.of("s", "\ud800x")));
        assertEquals("[\"x\\udc00\"]", eval("$string([s])", Map.of("s", "x\udc00")));
    }

    @Test
    public void stringOfLargeNumbers() {
        assertEquals("12345678901234567000", eval("$string(12345678901234567000)"));
        assertEquals("-100000000000000000000", eval("$string(-1e20)"));
        assertEquals("[10000000000000000000]", eval("$string([1e19])"));
        assertEquals("1e+21", eval("$string(1e21)"));
        assertEquals("1.2345678901234568e+25", eval("$string(1.2345678901234568e25)"));
        assertEquals("0.3", eval("$string(0.1+0.2)"));
        // Long stays exact
        assertEquals("9007199254740993", eval("$string(a)", Map.of("a", 9007199254740993L)));
    }

    @Test
    public void stringOfFractionRoundedToWholeNumber() {
        // 2.3*100 is 229.99999999999997
        assertEquals("230", eval("$string(2.3*100)"));
        assertEquals("-230", eval("$string(-2.3*100)"));
        assertEquals("Total: 230", eval("'Total: ' & 2.3*100"));
        assertEquals("{\"a\":[700]}", eval("$string({'a':[0.07*10000]})"));
        assertEquals("1000000", eval("$string(999999.9999999999)"));
        assertEquals("1000000000000000", eval("$string(999999999999999.9)"));
        assertEquals("231", eval("$string(2.31*100)"));
        assertEquals("1e-7", eval("$string(0.0000001)"));
        assertEquals("0.000001", eval("$string(0.000001)"));
    }

    @Test
    public void abs() {
        assertEquals(1.5, eval("$abs(a)", Map.of("a", -1.5f)));
        assertEquals(1.5, eval("$abs(a)", Map.of("a", new BigDecimal("-1.5"))));
        assertEquals(3L, ((Number)eval("$abs(-3)")).longValue());
    }

    @Test
    public void defaultLocaleIsIgnored() {
        Locale old = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertEquals("title", eval("$lowercase('TITLE')"));
            assertEquals("TITLE", eval("$uppercase('title')"));
            assertEquals("SIX", eval("$formatInteger(6,'W')"));
            assertNumber(6, "$parseInteger('SIX','W')");
            assertNumber(4, "$parseInteger('iv','i')");
        } finally {
            Locale.setDefault(old);
        }
    }

    @Test
    public void verticalTabIsWhitespace() {
        assertEquals(1, eval("\u000b1"));
        assertEquals(3, eval("a\u000b.b", Map.of("a", Map.of("b", 3))));
    }
}
