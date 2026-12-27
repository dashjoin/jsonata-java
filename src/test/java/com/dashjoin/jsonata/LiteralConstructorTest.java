package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
public class LiteralConstructorTest {

  @Test
  public void testResultBelongsToCaller() {
    var expr = jsonata("{'a': [1, {'b': [2]}]}");
    var expected = Map.of("a", List.of(1, Map.of("b", List.of(2))));
    var first = (Map<String, Object>) expr.evaluate(null);
    assertEquals(expected, first);
    var inner = (Map<String, Object>) ((List<Object>) first.get("a")).get(1);
    ((List<Object>) inner.get("b")).add(3);
    inner.put("c", 4);
    first.clear();
    assertEquals(expected, expr.evaluate(null));
  }

  @Test
  public void testNestedNull() {
    var result = (Map<String, Object>) jsonata("{'a': [null], 'b': null}").evaluate(null);
    assertEquals(1, ((List<Object>) result.get("a")).size());
    assertEquals(null, ((List<Object>) result.get("a")).get(0));
    assertEquals(true, result.containsKey("b"));
  }

  @Test
  public void testPredicateInsideConstructor() {
    assertEquals(List.of(2, 3), jsonata("[[1, 2][1], 3]").evaluate(null));
  }

  @Test
  public void testInvalidKeys() {
    assertEquals("D1009", assertThrows(JException.class, () -> jsonata("{'a': 1, 'a': 2}").evaluate(null)).getError());
    assertEquals("T1003", assertThrows(JException.class, () -> jsonata("{1: 2}").evaluate(null)).getError());
  }
}
