package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static com.dashjoin.jsonata.Jsonata.NULL_VALUE;
import static com.dashjoin.jsonata.JsonataTest.mapOf;
import static com.dashjoin.jsonata.JsonataTest.evaluateJsonata;
import static com.dashjoin.jsonata.JsonataTest.UNDEFINED;
import com.dashjoin.jsonata.JsonataTest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class NullSafetyTest {
    @Test
    public void testNullSafety() {
        Object res;
        res = jsonata("$sift(undefined, $uppercase)").evaluate(null);
        Assertions.assertEquals(null, res);
        
        res = jsonata("$each(undefined, $uppercase)").evaluate(null);
        Assertions.assertEquals(null, res);

        res = jsonata("$keys(null)").evaluate(null);
        Assertions.assertEquals(null, res);

        assertError("T0410", "$map(null, $uppercase)");
        
        assertError("T0410", "$filter(null, $uppercase)");

        assertError("T0410", "$single(null, $uppercase)");

        assertError("D3050", "$reduce(null, $uppercase)");

        res = jsonata("$lookup(null, 'anykey')").evaluate(null);
        Assertions.assertEquals(null, res);

        res = jsonata("$spread(null)").evaluate(null);
        Assertions.assertEquals(null, res);
    }
    
    static void assertError(String code, String expression) {
        JException e = Assertions.assertThrows(JException.class, () -> jsonata(expression).evaluate(null), expression);
        Assertions.assertEquals(code, e.getError(), expression);
    }

    public static List<Object> listWithNull() {
        return Arrays.asList(null, 1);
    }

    /** Java null inside lists and maps, as produced by common JSON parsers */
    static Map<String, Object> inputWithNulls() {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("x", null);
        o.put("y", 1);
        return new LinkedHashMap<>(Map.of("a", Arrays.asList(1, null, 2), "o", o));
    }

    @Test
    public void testNullInsideInput() {
        Map<String, Object> data = inputWithNulls();
        Map<String, Object> xNull = new LinkedHashMap<>();
        xNull.put("x", null);
        Assertions.assertEquals(List.of("number", "null", "number"), jsonata("$map(a, $type)").evaluate(data));
        Assertions.assertEquals(List.of("number", "null", "number"), jsonata("a.$type($)").evaluate(data));
        Assertions.assertEquals(Arrays.asList(1, null, 2), jsonata("a.$").evaluate(data));
        Assertions.assertEquals(true, jsonata("null in a").evaluate(data));
        Assertions.assertEquals(true, jsonata("a = [1,null,2]").evaluate(data));
        Assertions.assertEquals(true, jsonata("o = {'y':1,'x':null}").evaluate(data));
        Assertions.assertEquals(1, jsonata("$count(a[$=null])").evaluate(data));
        Assertions.assertEquals("1,null,2", jsonata("$reduce(a, function($p,$c){$p & ',' & $string($c)})").evaluate(data));
        Assertions.assertEquals(List.of("xnull", "y1"), jsonata("$each(o, function($v,$k){$k & $string($v)})").evaluate(data));
        Assertions.assertEquals(xNull, jsonata("$sift(o, function($v){$v=null})").evaluate(data));
        Assertions.assertEquals(inputWithNulls(), jsonata("$").evaluate(data));
        Assertions.assertEquals(inputWithNulls(), data, "input must not be modified");
        // the input itself: Java null still means undefined
        Assertions.assertEquals(false, jsonata("$exists($)").evaluate(null));
    }

    @Test
    public void testNullInsideOtherData() {
        String types = "$x.$type($)";
        List<String> expected = List.of("null", "number");
        List<Object> list = Arrays.asList(null, 1);

        Jsonata expr = jsonata(types);
        Jsonata.Frame env = expr.createFrame();
        env.bind("x", list);
        Assertions.assertEquals(expected, expr.evaluate(null, env));

        expr = jsonata(types);
        expr.assign("x", list);
        Assertions.assertEquals(expected, expr.evaluate(null));

        // results of custom functions
        expr = jsonata("$f().$type($)");
        expr.registerFunction("f", () -> list);
        Assertions.assertEquals(expected, expr.evaluate(null));
        expr = jsonata("$f().$type($)");
        expr.registerFunction("f", new Jsonata.JFunction((input, args) -> list, null));
        Assertions.assertEquals(expected, expr.evaluate(null));

        expr.registerFunction("f", Jsonata.function("f", "<:a>", NullSafetyTest.class, null, "listWithNull"));
        Assertions.assertEquals(expected, expr.evaluate(null));

        Assertions.assertEquals(expected, jsonata("$clone([null,1]).$type($)").evaluate(null));
        Assertions.assertEquals(expected, jsonata("({'a':[null,1],'b':{}} ~> |b|{'c':1}|).a.$type($)").evaluate(null));
    }

    @Test
    public void testNullArgument() {
        Assertions.assertEquals(1, jsonata("$count(null)").evaluate(null));
        Assertions.assertEquals("null", jsonata("$map(null, $string)").evaluate(null));
        Assertions.assertEquals(true, jsonata("$not(null)").evaluate(null));
        assertError("T0412", "$sum(null)");
        assertError("T0412", "$join(null)");
        assertError("T0410", "$uppercase(null)");
        assertError("T0410", "$substring('hello', null)");
        assertError("T0410", "$clone(null)");
        assertError("T0410", "$map([1], $uppercase)");
        assertError("T0410", "(function($x)<s:s>{$x})(null)");
        assertError("T0411", "[null].$uppercase()"); // context value
        assertError("D3070", "$sort([1,null])");
        // undefined is still accepted
        Assertions.assertNull(jsonata("$uppercase(missing)").evaluate(null));
        Assertions.assertNull(jsonata("$sum(missing)").evaluate(null));
    }

    @Test
    public void testFilterNull() {
        var x = Jsonata.jsonata("$filter($, function($v, $i, $a){$v})").evaluate(Arrays.asList(1, null));
        Assertions.assertEquals(1, x);
    }
    
    @Test
    public void testNotNull() {
        Assertions.assertNull(Jsonata.jsonata("$not($)").evaluate(null));
    }
    
    @Test
    public void testArrayContainingNull() {
        List<String> list = new ArrayList<>();
        list.add(null);
        Assertions.assertFalse((boolean)jsonata("$ ? true : false").evaluate(list));
        list.add("test");
        Assertions.assertTrue((boolean)jsonata("$ ? true : false").evaluate(list));
    }
    
    @Test
    public void testSingleNull() {
        var x = Jsonata.jsonata("$single($, function($v, $i, $a){ $v })").evaluate(Arrays.asList(null, 1));
        Assertions.assertEquals(1, x);
    }
    
    @Test
    public void testArrayIndexPreservesNull() {
        // Indexing into an array element that is JSON null must yield null,
        // not be filtered out as if it were undefined.
        Map<String, Object> data = Map.of("data", List.of(
            Arrays.asList(1, null, 3),
            Arrays.asList(2, null, 4),
            Arrays.asList(3, null, 5)));
        Object res = jsonata("[$map(data, function($row) { $row[1] })]").evaluate(data);
        Assertions.assertEquals(Arrays.asList(null, null, null), res);
    }

    @Test
    public void testFilterNullLookup() {
      var x = Jsonata.jsonata("$filter($, function($v, $i, $a){$lookup($v, 'content')})").evaluate(
          Arrays.asList(Map.of("content", "some"), Map.of()));
      Assertions.assertEquals(Map.of("content", "some"), x);
    }

    @Test
    public void testOutputConvertNulls() {
        Jsonata j = jsonata("$");
        Jsonata j2 = jsonata("$");
        j2.setOutputConvertNulls(false);

        Assertions.assertTrue(j.isOutputConvertNulls());
        Assertions.assertFalse(j2.isOutputConvertNulls());

        Object res, res2;
        res = j.evaluate(Jsonata.NULL_VALUE);
        res2 = j2.evaluate(Jsonata.NULL_VALUE);

        Assertions.assertEquals(null, res);
        Assertions.assertEquals(Jsonata.NULL_VALUE, res2);

        res = j.evaluate(null);
        res2 = j2.evaluate(null);

        Assertions.assertEquals(null, res);
        Assertions.assertEquals(null, res2);
    }

    /**
     * Executes expression without output null conversion
     */
    Object executeJsonataRaw(String expression, Object input) {
        var expr = jsonata(expression);
        expr.setOutputConvertNulls(false);
        var result = expr.evaluate(input);
        return result;
    }

    @Test
    public void testJavaNullVsUndefined() throws Exception {
        JsonataTest test = new JsonataTest();

        Assertions.assertTrue(test.runTestCase("test-undefined", mapOf(
            "expr", "undefined",
            "undefinedResult", true)));

        Assertions.assertTrue(test.runTestCase("test-null", mapOf(
            "expr", "null",
            "result", null)));

        // Test various evaluations raw vs cooked, returning null or undefined
        var res = executeJsonataRaw("null", null);
        Assertions.assertEquals(Jsonata.NULL_VALUE, res);
        
        res = executeJsonataRaw("$", NULL_VALUE);
        Assertions.assertEquals(Jsonata.NULL_VALUE, res);
        
        res = executeJsonataRaw("$", null);
        Assertions.assertEquals(null, res);

        res = executeJsonataRaw("no_match", null);
        Assertions.assertEquals(null, res);

        res = evaluateJsonata("null", null, null);
        Assertions.assertNull(res);

        res = evaluateJsonata("no_match", null, null);
        Assertions.assertEquals(UNDEFINED, res);

        res = evaluateJsonata("{}.a", null, null);
        Assertions.assertEquals(UNDEFINED, res);

        res = executeJsonataRaw("{\"a\":null}.a", null);
        Assertions.assertEquals(Jsonata.NULL_VALUE, res);

        res = evaluateJsonata("{\"a\":null}.a", null, null);
        Assertions.assertEquals(null, res);

        res = executeJsonataRaw("{\"a\":null}.b", null);
        Assertions.assertNull(res);

        res = evaluateJsonata("{\"a\":null}.b", null, null);
        Assertions.assertEquals(UNDEFINED, res);

        res = evaluateJsonata("[a,null,b][0]", null, null);
        Assertions.assertEquals(null, res);

        res = executeJsonataRaw("$[1]", List.of(42, Jsonata.NULL_VALUE));
        Assertions.assertEquals(NULL_VALUE, res);

        res = executeJsonataRaw("$[2]", List.of(42, Jsonata.NULL_VALUE));
        Assertions.assertEquals(null, res);

        res = evaluateJsonata("$[2]", List.of(42, Jsonata.NULL_VALUE), null);
        Assertions.assertEquals(UNDEFINED, res);

        res = jsonata("$").evaluate(Jsonata.NULL_VALUE);
        Assertions.assertNull(res);

        //
        res = executeJsonataRaw("{'a':$}", Jsonata.NULL_VALUE);
        Assertions.assertEquals(Jsonata.NULL_VALUE, ((Map)res).get("a"));

        res = executeJsonataRaw("{'a':$}", null);
        Assertions.assertEquals("{}", ""+res);

        res = executeJsonataRaw("{'a':{'b':$}}",null);
        Assertions.assertEquals("{a={}}", ""+res);

        res = executeJsonataRaw("[$]", List.of(Jsonata.NULL_VALUE, Jsonata.NULL_VALUE));
        Assertions.assertEquals(List.of(Jsonata.NULL_VALUE, Jsonata.NULL_VALUE), res);

        res = evaluateJsonata("[$]", List.of(Jsonata.NULL_VALUE, Jsonata.NULL_VALUE), null);
        Assertions.assertEquals(Arrays.asList(null, null), res);
    }

    @Test
    public void testConvertNullsDoesNotModifyInput() {
        List<Object> list = new ArrayList<>(Arrays.asList(NULL_VALUE, 1));
        Map<String, Object> map = new java.util.HashMap<>(Map.of("p", list));
        Object res = Utils.convertNulls(map);
        Assertions.assertEquals(Arrays.asList(null, 1), ((Map)res).get("p"));
        Assertions.assertEquals(Arrays.asList(NULL_VALUE, 1), list);
    }

    @Test
    public void testNestedEvaluateInCustomFunctionKeepsJsonNull() {
        // the nested evaluate converts NULL_VALUE in its result, which is the outer expression's data
        var expr = jsonata("( $t := {'p':[null, 1]}; $echo($t); $t.p.$type($) )");
        expr.registerFunction("echo", (Object x) -> jsonata("$").evaluate(x));
        Assertions.assertEquals(List.of("null", "number"), expr.evaluate(null));
    }
}
