package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * JException.getLocation() is the position reported by jsonata-js, i.e. the end of the token
 */
public class ErrorPositionTest {

    static void assertPosition(String code, int position, String expr) {
        JException e = assertThrows(JException.class, () -> jsonata(expr).evaluate(null), expr);
        assertEquals(code, e.getError(), expr);
        assertEquals(position, e.getLocation(), expr);
    }

    @Test
    public void operators() {
        assertPosition("T2001", 5, "'a' + 1");
        assertPosition("T2002", 7, "1 + 2 * 'a'");
        assertPosition("T2003", 6, "[1.5..3]");
        assertPosition("T2004", 4, "[1..'a']");
        assertPosition("D2014", 4, "[1..1e9]");
        assertPosition("T2009", 3, "1 > 'x'");
        assertPosition("T2010", 6, "true < 1");
        // like in JS, "and" and "or" report their own position
        assertPosition("T2009", 8, "1=1  and 1 > 'x'");
    }

    @Test
    public void prefixOperators() {
        assertPosition("D1002", 5, "1 + -'a'");
        assertPosition("T1003", 5, "1 & {1:2}");
        assertPosition("D1009", 1, "{'a':1,'a':2}");
        assertPosition("S0210", 11, "foo{'a':1}{'b':2}");
    }

    @Test
    public void variableBinding() {
        for (String op : new String[] { "@", "#" }) {
            assertPosition("S0214", 7, "people" + op);
            assertPosition("S0214", 8, "people" + op + " ");
            assertPosition("S0214", 10, "people@$p" + op);
            assertPosition("S0214", 8, "people" + op + "1");
        }
        JException e = assertThrows(JException.class, () -> jsonata("people@"));
        assertEquals("The right side of \"@\" must be a variable name (start with $)", e.getMessage());
    }

    @Test
    public void functions() {
        assertPosition("D3060", 10, "1 + $sqrt(-1)");
        assertPosition("D3061", 7, "$power(0,-1)");
        assertPosition("D3138", 8, "$single([1,1])");
        assertPosition("D3140", 11, "$decodeUrl('a%')");
        assertPosition("D3050", 8, "$reduce([1,2],function($a){1})");
        assertPosition("T1006", 4, "foo()");
    }

    @Test
    public void nestedFunctions() {
        // like in JS, the position is the one of the outermost function call
        assertPosition("T2009", 5, "$map([1],function($v){$v > 'x'})");
        assertPosition("D3060", 5, "$map([1],function($v){$sqrt(-$v)})");
        assertPosition("T2009", 35, "($f:=function($v){$v > 'x'}; 1; $f(1))");
    }

    @Test
    public void signatures() {
        assertPosition("S0401", 15, "function($x)<n<n>:n>{1}");
        assertPosition("S0402", 14, "function($a)<(n<n>):n>{1}");
    }
}
