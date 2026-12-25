package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.dashjoin.jsonata.Jsonata.JFunction;

/**
 * The expected texts are the messages of jsonata-js, unless noted otherwise
 */
public class ErrorMessageTest {

    static JException error(String expr) {
        return assertThrows(JException.class, () -> jsonata(expr).evaluate(null), expr);
    }

    static void assertMessage(String expected, String expr) {
        assertEquals(expected, error(expr).getMessage(), expr);
    }

    @Test
    public void functionName() {
        String uppercase = "Argument 1 of function \"uppercase\" does not match function signature";
        assertMessage(uppercase, "$uppercase(1)");
        // called by another function: not the name of the outer function
        assertMessage(uppercase, "$map([1],function($v){$uppercase($v)})");
        assertMessage(uppercase, "$sort([2,1],function($a,$b){$uppercase($a)})");
        assertMessage(uppercase, "$replace('abc',/b/,function($m){$uppercase(1)})");
        assertMessage(uppercase, "$map([1],$uppercase)");
        assertMessage("Argument 2 of function \"f\" does not match function signature",
            "($f := function($a,$b)<ns>{$a}; $f(1,2))");

        Jsonata j = jsonata("$map([1],$custom)");
        j.registerFunction("custom", new JFunction((input, args) -> null, "<s:s>"));
        assertEquals("Argument 1 of function \"custom\" does not match function signature",
            assertThrows(JException.class, () -> j.evaluate(null)).getMessage());
    }

    @Test
    public void signatureErrors() {
        assertMessage("Argument 1 of function \"sum\" must be an array of \"numbers\"", "$sum(['a'])");
        assertMessage("Argument 1 of function \"join\" must be an array of \"strings\"", "$join([1])");
        assertMessage("Argument 1 of function \"max\" must be an array of \"numbers\"", "$map(['a'],function($v){$max($v)})");
        assertMessage("Context value is not a compatible type with argument 1 of function \"substring\"", "[5].$substring(1)");
        JException e = error("$sum(['a'])");
        assertEquals(1, e.getCurrent());
        assertEquals("sum", e.getExpected());
        assertFalse(e.getDetailedErrorMessage().contains("{{"), e.getDetailedErrorMessage());
    }

    @Test
    public void values() {
        assertMessage("The values 1 and \"x\" either side of operator \">\" must be of the same data type", "1 > 'x'");
        assertMessage("Cannot negate a non-numeric value: \"abc\"", "-'abc'");
        assertMessage("Key in object structure must evaluate to a string; got: [1,2]", "{[1,2]:1}");
        assertMessage("Key in object structure must evaluate to a string; got: {\"a\":\"b\"}", "{{'a':'b'}:1}");
        assertMessage("The radix of the formatBase function must be between 2 and 36.  It was given 1", "$formatBase(255,1)");
        assertMessage("Number out of range: \"1e400\"", "1e400");
        assertMessage("Parameter 1 of function definition must be a variable name (start with $)", "function(a){1}");
        assertMessage("Expected \"]\", got 2", "[1 2]");
        assertMessage("The literal value null cannot be used as a step within a path expression", "null.a");
        assertMessage("The insert/update clause of the transform expression must evaluate to an object: null",
            "{'a':{'b':1}} ~> |a|null|");
        // quotes, backslashes and % are not special
        assertMessage("Cannot negate a non-numeric value: \"100% \\\"$1\\\\\"", "-'100% \"$1\\\\'");
        // differs from JS, which prints the internal function object
        assertMessage("Cannot negate a non-numeric value: function", "-$string");
    }

    @Test
    public void rawValues() {
        assertEquals("Attempted to invoke a non-function. Did you mean $sum?", error("sum([1])").getMessage());
        assertEquals("50% {{token}}", error("$error('50% {{token}}')").getMessage());
        assertEquals("$error() function evaluated", error("$error('')").getMessage());
        assertEquals("$assert() statement failed", error("$assert(false,'')").getMessage());
    }

    @Test
    public void evalReportsTheCause() {
        JException e = error("$eval('\"a\"-1')");
        assertEquals("Dynamic error evaluating the expression passed to function eval: "
            + "\"The left side of the \\\"-\\\" operator must evaluate to a number\"", e.getMessage());
        assertNotNull(e.getCause());
        assertMessage("Syntax error in expression passed to function eval: \"Unexpected end of expression\"", "$eval('1+')");
    }

    @Test
    public void emptyReplacePattern() {
        assertEquals("D3010", error("$replace('abc','','x')").getError());
        assertMessage("Second argument of replace function cannot be an empty string", "$replace('abc','','x')");
    }

    @Test
    public void allPlaceholdersAreFilled() {
        for (String code : Jsonata.errorCodes.keySet()) {
            String msg = new JException(code, -1, "a", 2, List.of(Map.of("b", 3))).getMessage();
            assertFalse(msg.contains("{{"), msg);
            assertFalse(msg.contains("Object"), msg);
        }
    }
}
