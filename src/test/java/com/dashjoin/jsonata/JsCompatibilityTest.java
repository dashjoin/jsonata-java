package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.dashjoin.jsonata.Jsonata.Fn1;
import com.dashjoin.jsonata.Jsonata.Fn2;
import com.dashjoin.jsonata.Jsonata.Fn3;
import com.dashjoin.jsonata.Jsonata.JFunction;
import com.dashjoin.jsonata.Jsonata.Options;

/**
 * Valid expressions that used to crash in Java. Expected values are the results of jsonata-js,
 * except for the Java-only API (options, Java lambdas, immutable input).
 */
public class JsCompatibilityTest {

    static Object eval(String expr) {
        return eval(expr, null);
    }

    static Object eval(String expr, Object data) {
        return jsonata(expr).evaluate(data);
    }

    static String error(String expr) {
        return assertThrows(JException.class, () -> eval(expr)).getError();
    }

    static Object evalWith(String expr, Object function) {
        Jsonata j = jsonata(expr);
        Jsonata.Frame env = j.createFrame();
        env.bind("f", function);
        return j.evaluate(null, env);
    }

    @Test
    public void sortMixedNumberTypes() {
        assertEquals(Arrays.asList(1.5, 2, 3), eval("$sort([3,1.5,2])"));
        assertEquals(Arrays.asList(1, 3, 10000000000L), eval("$sort([1,10000000000,3])"));
        assertEquals(Arrays.asList(1, new BigDecimal("1.5"), 2L),
            eval("$sort(a)", Map.of("a", List.of(2L, new BigDecimal("1.5"), 1))));
        // same type: exact order, also where double loses precision
        assertEquals(Arrays.asList(Long.MAX_VALUE - 1, Long.MAX_VALUE),
            eval("$sort(a)", Map.of("a", List.of(Long.MAX_VALUE, Long.MAX_VALUE - 1))));
        assertEquals(Arrays.asList("a", "b"), eval("$sort(['b','a'])"));
    }

    @Test
    public void comments() {
        assertEquals(1, eval("1 /* c */"));
        assertEquals(1, eval("1/**/"));
        assertEquals(1, eval("/***/1"));
        assertEquals(3, eval("1 /* a */ + /* b */ 2 /* c */\n"));
        assertEquals("S0207", error("/* c */"));
        assertEquals("S0106", error("/*"));
        assertEquals("S0106", error("/*/"));
        assertEquals("S0106", error("1 /* c"));
        assertEquals("S0207", error("1/"));
        assertEquals("S0302", error("/"));
    }

    @Test
    public void rangeWithoutSequenceLimit() {
        List<Integer> expected = Arrays.asList(1, 2, 3);
        assertEquals(expected, jsonata("[1..3]", Options.builder().timeout(5000L).build()).evaluate(null));
        assertEquals(expected, jsonata("[1..3]", Options.builder().stack(500).build()).evaluate(null));
        JException e = assertThrows(JException.class,
            () -> jsonata("[1..3]", Options.builder().sequence(2).build()).evaluate(null));
        assertEquals("D2015", e.getError());
    }

    @Test
    public void indexAfterSort() {
        Object data = Map.of("d", List.of(Map.of("a", 2), Map.of("a", 1)));
        assertEquals(Map.of("i", 0, "a", 1), eval("d^(a)[0]#$i.{'i':$i,'a':a}", data));
        assertEquals(Arrays.asList(Map.of("i", 0, "a", 1), Map.of("i", 1, "a", 2)),
            eval("d^(a)#$i.{'i':$i,'a':a}", data));
    }

    @Test
    public void undefinedStringArguments() {
        assertEquals("hello", eval("$substring('hello', missing)"));
        assertEquals("", eval("$substring('hello', missing, 2)"));
        assertEquals("abc", eval("$substringAfter('abc', missing)"));
    }

    @Test
    public void regexAsHigherOrderFunction() {
        assertEquals("a", eval("$map(['a'], /a/).match"));
        assertEquals("ab", eval("$filter(['ab','b'], /a/)"));
        assertEquals("ab", eval("$single(['ab','b'], /a/)"));
        assertEquals(Map.of("x", "ab"), eval("$sift({'x':'ab','y':'b'}, /a/)"));
    }

    @Test
    public void groupEmptyList() {
        assertEquals(Map.of("a", 1), eval("e{'a':1}", Map.of("e", List.of())));
        List<Object> input = new ArrayList<>();
        assertEquals(Map.of("a", 1), eval("e{'a':1}", Map.of("e", input)));
        assertTrue(input.isEmpty(), "input data must not be changed");
    }

    @Test
    public void nameWithMinimumWidthOnly() {
        assertEquals("January", eval("$fromMillis(0, '[MNn,3]')"));
        assertEquals("Jan", eval("$fromMillis(0, '[MNn,3-3]')"));
    }

    @Test
    public void javaLambdaAsHigherOrderFunction() {
        Fn1<Integer, Object> twice = x -> x * 2;
        Fn1<Integer, Object> big = x -> x > 1;
        Fn2<Integer, Integer, Object> add = (x, y) -> x + y;
        Fn2<Integer, Integer, Object> greater = (x, y) -> x > y;
        Fn3<Integer, Integer, List<?>, Object> all = (x, i, l) -> x + i + l.size();
        assertEquals(Arrays.asList(2, 4), evalWith("$map([1,2], $f)", twice));
        assertEquals(Arrays.asList(5, 7), evalWith("$map([5,6], $f)", add));
        assertEquals(Arrays.asList(3, 5), evalWith("$map([1,2], $f)", all));
        assertEquals(Arrays.asList(2, 3), evalWith("$filter([1,2,3], $f)", big));
        assertEquals(6, evalWith("$reduce([1,2,3], $f)", add));
        assertEquals(Arrays.asList(1, 2, 3), evalWith("$sort([3,1,2], $f)", greater));
    }

    @Test
    public void functionWithoutSignatureAsHigherOrderFunction() {
        assertEquals(Arrays.asList(1, 2),
            evalWith("$map([1,2], $f)", new JFunction((input, args) -> args.get(0), null)));
        Fn2<Integer, Integer, Object> add = (x, y) -> x + y;
        assertEquals(6, evalWith("$reduce([1,2,3], $f)", new JFunction(add, null)));
    }

    @Test
    public void replaceKeepsErrorOfCallback() {
        JException e = assertThrows(JException.class, () -> eval("$replace('abc',/b/,function($m){$error('boom')})"));
        assertEquals("D3137", e.getError());
        assertEquals("boom", e.getMessage());
        assertEquals("D3137", error("$replace('abc',/b/,function($m){$replace('b',/b/,function($n){$error('inner')})})"));
        assertEquals("T2002", error("$replace('abc',/b/,function($m){1+'a'})"));
        assertEquals("T0410", error("$replace('abc',/b/,function($m){$uppercase(1)})"));

        // exceptions of Java functions
        IllegalStateException ex = new IllegalStateException("java");
        Jsonata j = jsonata("$replace('abc',/b/,function($m){$f($m.match)})");
        j.registerFunction("f", (Fn1<String, String>) x -> { throw ex; });
        Throwable t = assertThrows(RuntimeException.class, () -> j.evaluate(null));
        while (t != ex && t.getCause() != null)
            t = t.getCause();
        assertEquals(ex, t);
    }

    @Test
    public void replaceCallbackMustReturnString() {
        for (String res : new String[] { "1", "null", "$missing", "['x']" })
            assertEquals("D3012", error("$replace('abc',/b/,function($m){" + res + "})"));
        // not called
        assertEquals("abc", eval("$replace('abc',/x/,function($m){1})"));
        assertEquals("abc", eval("$replace('abc',/b/,function($m){1},0)"));
    }

    @Test
    public void sortKeepsErrorOfComparator() {
        JException e = assertThrows(JException.class, () -> eval("$sort([2,1],function($a,$b){$error('boom')})"));
        assertEquals("D3137", e.getError());
        assertEquals("boom", e.getMessage());
        assertEquals("T2002", error("$sort([2,1],function($a,$b){1+'a'})"));
        assertEquals("T0410", error("$sort([2,1],function($a,$b){$uppercase($a)})"));
        // not called
        assertEquals(Arrays.asList(1), eval("$sort([1],function($a,$b){$error('boom')})"));

        // exceptions of Java functions
        IllegalStateException ex = new IllegalStateException("java");
        Jsonata j = jsonata("$sort([2,1],function($a,$b){$f($a)})");
        j.registerFunction("f", (Fn1<Object, Object>) x -> { throw ex; });
        Throwable t = assertThrows(RuntimeException.class, () -> j.evaluate(null));
        while (t != ex && t.getCause() != null)
            t = t.getCause();
        assertEquals(ex, t);
    }

    @Test
    public void sortWithMissingValues() {
        // some items have no price: List.sort throws "Comparison method violates its general contract!"
        Random random = new Random(1);
        for (int run = 0; run < 50; run++) {
            List<Object> orders = new ArrayList<>();
            for (int i = 0; i < 100; i++)
                orders.add(random.nextInt(5) == 0 ? Map.of("id", i) : Map.of("id", i, "price", random.nextInt(100)));
            List<?> res = (List<?>)eval("$sort($,function($l,$r){$l.price > $r.price})", orders);
            assertEquals(100, res.size());
            assertEquals(new HashSet<>(orders), new HashSet<>(res));
        }
    }

    @Test
    public void sortOrderOfJs() {
        // results of jsonata-js
        String data = "[{'i':0,'p':5},{'i':1},{'i':2,'p':1},{'i':3,'p':4},{'i':4},{'i':5,'p':2}]";
        assertEquals(Arrays.asList(3, 0, 1, 2, 4, 5), eval("$sort(" + data + ",function($l,$r){$l.p > $r.p}).i"));
        // equal values: > is stable, >= is not
        String equal = "[{'i':0,'p':1},{'i':1,'p':1},{'i':2,'p':0},{'i':3,'p':1}]";
        assertEquals(Arrays.asList(2, 0, 1, 3), eval("$sort(" + equal + ",function($l,$r){$l.p > $r.p}).i"));
        assertEquals(Arrays.asList(2, 3, 1, 0), eval("$sort(" + equal + ",function($l,$r){$l.p >= $r.p}).i"));
        assertEquals(Arrays.asList(5, 4, 3, 2, 1), eval("$sort([1,2,3,4,5],function($l,$r){true})"));
    }
}
