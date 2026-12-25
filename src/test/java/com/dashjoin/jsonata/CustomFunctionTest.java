package com.dashjoin.jsonata;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import com.dashjoin.jsonata.Jsonata.Fn3;
import com.dashjoin.jsonata.Jsonata.FnVarArgs;
import com.dashjoin.jsonata.Jsonata.JFunction;
import com.dashjoin.jsonata.Jsonata.JFunctionCallable;

public class CustomFunctionTest {

  @Test
  public void testSupplier() {
    var expression = Jsonata.jsonata("$greet()");
    expression.registerFunction("greet", () -> "Hello world");
    Assertions.assertEquals("Hello world", expression.evaluate(null));
  }

  @Test
  public void testEval() {
    var expression = Jsonata.jsonata("$eval('$greet()')");
    expression.registerFunction("greet", () -> "Hello world");
    Assertions.assertEquals("Hello world", expression.evaluate(null));
  }

  @Test
  public void testEvalWithParams() {
    var expression = Jsonata.jsonata("($eval('$greet()'))");
    expression.registerFunction("greet", () -> "Hello world");
    Assertions.assertEquals("Hello world", expression.evaluate(null));
  }

  @Test
  public void testUnary() {
    var expression = Jsonata.jsonata("$echo(123)");
    expression.registerFunction("echo", (x) -> x);
    Assertions.assertEquals(123, expression.evaluate(null));
  }

  @Test
  public void testBinary() {
    var expression = Jsonata.jsonata("$add(21, 21)");
    expression.registerFunction("add", (Integer a, Integer b) -> a + b);
    Assertions.assertEquals(42, expression.evaluate(null));
  }

  @Test
  public void testTernary() {
    var expression = Jsonata.jsonata("$abc(a,b,c)");
    expression.registerFunction("abc", new JFunction(new JFunctionCallable() {
      @SuppressWarnings("rawtypes")
      @Override
      public Object call(Object input, List args) throws Throwable {
        return (String) args.get(0) + (String) args.get(1) + (String) args.get(2);
      }
    }, "<sss:s>"));
    Assertions.assertEquals("abc", expression.evaluate(Map.of("a", "a", "b", "b", "c", "c")));
  }

  /**
   * Lambdas use no signature - in case of an error, a ClassCastException is thrown
   */
  @Test
  public void testLambdaSignatureError() {
    var expression = Jsonata.jsonata("$append(1, 2)");
    expression.registerFunction("append", (Integer a, Boolean b) -> "" + a + b);
    Assertions.assertThrowsExactly(ClassCastException.class, () -> expression.evaluate(null));
  }

  /**
   * provide signature: number, boolean => string
   */
  @Test
  public void testJFunctionSignatureError() {
    var expression = Jsonata.jsonata("$append(1, 2)");
    expression.registerFunction("append", new JFunction(new JFunctionCallable() {
      @Override
      public Object call(Object input, @SuppressWarnings("rawtypes") List args) throws Throwable {
        return "" + args.get(0) + args.get(1);
      }
    }, "<nb:s>"));
    JException ex =
        Assertions.assertThrowsExactly(JException.class, () -> expression.evaluate(null));
    Assertions.assertEquals("T0410", ex.getError());
    Assertions.assertEquals("append", ex.getExpected());
  }

  /**
   * Java lambdas on both sides of the ~> operator
   */
  @Test
  public void testLambdaApply() {
    Assertions.assertEquals("<a>", evalWithLambdas("'a' ~> $f"));
    Assertions.assertEquals("<A>", evalWithLambdas("'a' ~> $uppercase ~> $f"));
    Assertions.assertEquals("<<a>>", evalWithLambdas("'a' ~> $f ~> $f"));
    // undefined and null are passed on
    Assertions.assertEquals("<null>", evalWithLambdas("missing ~> $f"));
    Assertions.assertEquals("<null>", evalWithLambdas("null ~> $f"));
    // missing arguments are null
    Assertions.assertEquals("anull", evalWithLambdas("'a' ~> $g"));
    // invocation and partial application
    Assertions.assertEquals("ab", evalWithLambdas("'a' ~> $g('b')"));
    Assertions.assertEquals("ba", evalWithLambdas("'a' ~> $g('b', ?)"));
  }

  /**
   * f ~> g creates a new function
   */
  @Test
  public void testLambdaChain() {
    Assertions.assertEquals("<A>", evalWithLambdas("($h := $uppercase ~> $f; $h('a'))"));
    Assertions.assertEquals("<A>", evalWithLambdas("($h := $f ~> $uppercase; $h('a'))"));
    Assertions.assertEquals("<<a>>", evalWithLambdas("($h := $f ~> $f; $h('a'))"));
    Assertions.assertEquals("<a!>", evalWithLambdas("($h := function($x){$x & '!'} ~> $f; $h('a'))"));
    Assertions.assertEquals(List.of("<A>", "<B>"), evalWithLambdas("$map(['a','b'], $uppercase ~> $f)"));
  }

  /**
   * lambdas with more than two or any number of parameters
   */
  @Test
  public void testLambdaManyParameters() {
    Fn3<Object, Object, Object, Object> f3 = (a, b, c) -> "" + a + b + c;
    FnVarArgs<Object> count = args -> args.size();
    Map<String, Object> expected = Map.of(
        "$f3(1,2,3)", "123",
        "$f3(1)", "1nullnull",
        "1 ~> $f3(2,3)", "123",
        "1 ~> $f3", "1nullnull",
        "$count(1,2,3)", 3,
        "1 ~> $count", 1);
    for (var e : expected.entrySet()) {
      var expression = Jsonata.jsonata(e.getKey());
      var env = expression.createFrame();
      env.bind("f3", f3);
      env.bind("count", count);
      Assertions.assertEquals(e.getValue(), expression.evaluate(null, env), e.getKey());
    }
  }

  @Test
  public void testApplyNonFunction() {
    JException ex = Assertions.assertThrowsExactly(JException.class, () -> evalWithLambdas("'a' ~> 1"));
    Assertions.assertEquals("T2006", ex.getError());
  }

  private static Object evalWithLambdas(String expr) {
    var expression = Jsonata.jsonata(expr);
    expression.registerFunction("f", (Object a) -> "<" + a + ">");
    expression.registerFunction("g", (Object a, Object b) -> "" + a + b);
    return expression.evaluate(null);
  }
}
