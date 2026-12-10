package com.dashjoin.jsonata;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

public class RegexTest {
    @Test
    public void testRegex() {
        var expression = Jsonata.jsonata("/^test.*$/");
        Object evaluate = expression.evaluate(null);
        String expected = "^test.*$";
        Assertions.assertEquals(expected, evaluate.toString());
    }

    @Test
    public void testEvalRegex() {
        var expression = Jsonata.jsonata("$eval('/^test.*$/')");
        Object evaluate = expression.evaluate(null);
        String expected = "^test.*$";
        Assertions.assertEquals(expected, evaluate.toString());
    }

    @Test
    public void testEvalRegexCheckAnswerData() {
        var expression = Jsonata.jsonata(
                "(\n" +
                        "    $matcher := $eval('/l/');\n" +
                        "    ('Hello World' ~> $matcher);\n" +
                        ")"
        );
        Map<String, Object> evaluate = (Map<String, Object>)(expression.evaluate(null));
        Assertions.assertEquals("l", evaluate.get("match"));
        Assertions.assertEquals(2, evaluate.get("start"));
        Assertions.assertEquals(3, evaluate.get("end"));
        Assertions.assertEquals(List.of("l"), evaluate.get("groups"));
        Assertions.assertInstanceOf(Jsonata.Fn0.class, evaluate.get("next"));
    }

    @Test
    public void testEvalRegexCallNextAndCheckResult() {
        var expression = Jsonata.jsonata(
                "(\n" +
                        "    $matcher := $eval('/l/');\n" +
                        "    ('Hello World' ~> $matcher).next();\n" +
                        ")"
        );
        Map<String, Object> evaluate = (Map<String, Object>)(expression.evaluate(null));
        Assertions.assertEquals("l", evaluate.get("match"));
        Assertions.assertEquals(3, evaluate.get("start"));
        Assertions.assertEquals(4, evaluate.get("end"));
        Assertions.assertEquals(List.of("l"), evaluate.get("groups"));
        Assertions.assertInstanceOf(Jsonata.Fn0.class, evaluate.get("next"));
    }

    /**
     * The groups array passed to a $replace callback function must contain the regex
     * capture groups only, like $match does. The whole match is reported in "match".
     */
    @Test
    public void testReplaceFunctionGroups() {
        // two capture groups: groups[0] is the first capture group, not the whole match
        Assertions.assertEquals("John|Doe",
                Jsonata.jsonata("$replace('John Doe', /(\\w+)\\s+(\\w+)/, "
                        + "function($m) { $m.groups[0] & '|' & $m.groups[1] })").evaluate(null));

        // the whole match is still available in "match"
        Assertions.assertEquals("[John Doe]",
                Jsonata.jsonata("$replace('John Doe', /(\\w+)\\s+(\\w+)/, "
                        + "function($m) { '[' & $m.match & ']' })").evaluate(null));

        // every match gets its own groups
        Assertions.assertEquals("a1 b2",
                Jsonata.jsonata("$replace('a1 b2', /([a-z])(\\d)/, "
                        + "function($m) { $m.groups[0] & $m.groups[1] })").evaluate(null));

        // no capture groups: groups is empty
        Assertions.assertEquals("0",
                Jsonata.jsonata("$replace('abc', /abc/, "
                        + "function($m) { $string($count($m.groups)) })").evaluate(null));

        // same groups as $match reports
        Assertions.assertEquals(
                Jsonata.jsonata("$string($match('John Doe', /(\\w+)\\s+(\\w+)/)[0].groups)").evaluate(null),
                Jsonata.jsonata("$replace('John Doe', /(\\w+)\\s+(\\w+)/, "
                        + "function($m) { $string($m.groups) })").evaluate(null));
    }
}
