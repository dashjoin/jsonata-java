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
        Assertions.assertEquals(List.of(), evaluate.get("groups"));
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
        Assertions.assertEquals(List.of(), evaluate.get("groups"));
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

    @Test
    public void testReplaceFunctionMatchOffsets() {
        Assertions.assertEquals("a1:2c",
                Jsonata.jsonata("$replace('abc', /b/, function($m) { $m.start & ':' & $m.end })").evaluate(null));
        Assertions.assertEquals("amatch,start,end,groups,nextc",
                Jsonata.jsonata("$replace('abc', /b/, function($m) { $join($keys($m), ',') })").evaluate(null));
    }

    @Test
    public void testReplaceFunctionNextDoesNotAdvanceReplacement() {
        Assertions.assertEquals("[b] [c] [-]",
                Jsonata.jsonata("$replace('a1 b2 c3', /([a-z])([0-9])/, function($m) { '[' & "
                        + "($exists($m.next()) ? $m.next().groups[0] : '-') & ']' })").evaluate(null));
    }

    @Test
    public void testReplaceFunctionNextCanSeePastReplacementLimit() {
        Assertions.assertEquals("[b] b2 c3",
                Jsonata.jsonata("$replace('a1 b2 c3', /([a-z])([0-9])/, "
                        + "function($m) { '[' & $m.next().groups[0] & ']' }, 1)").evaluate(null));
    }

    /**
     * https://github.com/dashjoin/jsonata-java/issues/146
     * A regex called as a function reports only the capture groups in "groups".
     */
    @Test
    public void testRegexFunctionGroups() {
        Assertions.assertEquals(List.of("John", "Smith"), Jsonata.jsonata(
                "('John Smith' ~> /(\\w+)\\s(\\w+)/).groups").evaluate(null));
        Assertions.assertEquals(List.of("b", "2"), Jsonata.jsonata(
                "('a1 b2' ~> /([a-z])(\\d)/).next().groups").evaluate(null));
        Assertions.assertNull(Jsonata.jsonata("('a1' ~> /([a-z])(\\d)/).next()").evaluate(null));
    }

    /**
     * https://github.com/dashjoin/jsonata-java/issues/146
     * Like jsonata-js, next() throws D1004 when the regex matches a zero length string.
     */
    @Test
    public void testRegexFunctionZeroLengthMatch() {
        Map<String, Object> first = (Map<String, Object>) Jsonata.jsonata("'abc' ~> /x*/").evaluate(null);
        Assertions.assertEquals("", first.get("match"));
        JException ex = Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("('abc' ~> /x*/).next()").evaluate(null));
        Assertions.assertEquals("D1004", ex.getError());
    }

    /**
     * The optional limit of $match is the maximum number of matches to return,
     * as in jsonata-js.
     */
    @Test
    public void testMatchLimit() {
        Assertions.assertNull(Jsonata.jsonata("$match('ababab', /ab/, 0)").evaluate(null));
        Assertions.assertEquals(0, Jsonata.jsonata("$match('ababab', /ab/, 1).index").evaluate(null));
        Assertions.assertEquals(List.of(0, 2), Jsonata.jsonata("$match('ababab', /ab/, 2).index").evaluate(null));
        Assertions.assertEquals(List.of(0, 2, 4), Jsonata.jsonata("$match('ababab', /ab/, 3).index").evaluate(null));
        Assertions.assertEquals(List.of(0, 2, 4), Jsonata.jsonata("$match('ababab', /ab/, 5).index").evaluate(null));
        Assertions.assertEquals(List.of(0, 2, 4), Jsonata.jsonata("$match('ababab', /ab/).index").evaluate(null));
    }

    /**
     * A fractional limit is rounded up as in jsonata-js, which loops while count < limit.
     * Only $split with a string separator truncates it.
     */
    @Test
    public void testFractionalLimit() {
        Assertions.assertEquals(0, Jsonata.jsonata("$match('ababab', /ab/, 0.5).index").evaluate(null));
        Assertions.assertEquals(List.of(0, 2), Jsonata.jsonata("$match('ababab', /ab/, 1.5).index").evaluate(null));

        Assertions.assertEquals("xabab", Jsonata.jsonata("$replace('ababab', /ab/, 'x', 0.5)").evaluate(null));
        Assertions.assertEquals("xxab", Jsonata.jsonata("$replace('ababab', /ab/, 'x', 1.5)").evaluate(null));
        Assertions.assertEquals("xxab", Jsonata.jsonata("$replace('ababab', 'ab', 'x', 1.5)").evaluate(null));

        Assertions.assertEquals(List.of("a"), Jsonata.jsonata("$split('a,b,c', /,/, 0.5)").evaluate(null));
        Assertions.assertEquals(List.of("a", "b"), Jsonata.jsonata("$split('a,b,c', /,/, 1.5)").evaluate(null));
        Assertions.assertEquals(List.of(), Jsonata.jsonata("$split('a,b,c', ',', 0.5)").evaluate(null));
        Assertions.assertEquals(List.of("a"), Jsonata.jsonata("$split('a,b,c', ',', 1.5)").evaluate(null));
        Assertions.assertEquals(List.of("a"), Jsonata.jsonata("$split('abc', '', 1.5)").evaluate(null));
    }

    @Test
    public void testNegativeFractionalLimit() {
        Assertions.assertEquals("D3040", Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("$match('ababab', /ab/, -0.5)").evaluate(null)).getError());
        Assertions.assertEquals("D3020", Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("$split('a,b,c', /,/, -0.5)").evaluate(null)).getError());
        Assertions.assertEquals("D3020", Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("$split('a,b,c', ',', -0.5)").evaluate(null)).getError());
        Assertions.assertEquals("D3011", Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("$replace('ababab', /ab/, 'x', -0.5)").evaluate(null)).getError());
    }

    /**
     * A limit above the integer range must neither fail nor loop limit times
     */
    @Test
    public void testLargeLimit() {
        Assertions.assertEquals(List.of(0, 2, 4), Jsonata.jsonata("$match('ababab', /ab/, 10000000000).index").evaluate(null));
        Assertions.assertEquals("xxx", Jsonata.jsonata("$replace('ababab', /ab/, 'x', 10000000000)").evaluate(null));
        Assertions.assertEquals(List.of("a", "b", "c"), Jsonata.jsonata("$split('a,b,c', /,/, 10000000000)").evaluate(null));
    }
}
