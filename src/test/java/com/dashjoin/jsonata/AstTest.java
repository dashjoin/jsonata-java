package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for the experimental read-only parse tree, see https://github.com/dashjoin/jsonata-java/issues/140
 */
public class AstTest {

  @Test
  public void testObjectConstructor() {
    AstNode root = jsonata("{ \"email\": E }").ast();
    Assertions.assertEquals("unary", root.getType());
    Assertions.assertEquals("{", root.getValue());
    Assertions.assertEquals(0, root.getPosition());
    Assertions.assertEquals(1, root.getObjectPairs().size());
    AstNode key = root.getObjectPairs().get(0).get(0);
    Assertions.assertEquals("string", key.getType());
    Assertions.assertEquals("email", key.getValue());
    Assertions.assertEquals("path", root.getObjectPairs().get(0).get(1).getType());
  }

  @Test
  public void testEmptyObject() {
    Assertions.assertEquals(0, jsonata("{}").ast().getObjectPairs().size());
  }

  @Test
  public void testBinaryValueIsString() {
    AstNode root = jsonata("1 + 2").ast();
    Assertions.assertEquals("binary", root.getType());
    Assertions.assertEquals("+", root.getValue());
    Assertions.assertEquals(3, root.getPosition());
    Assertions.assertEquals(1, root.getLhs().getPosition());
    Assertions.assertNull(root.getObjectPairs());
    Assertions.assertEquals("number", root.getLhs().getType());
    Assertions.assertEquals(1, root.getLhs().getValue());
    Assertions.assertEquals(2, root.getRhs().getValue());
  }

  @Test
  public void testLiteralValueTypes() {
    Assertions.assertEquals(1.5, jsonata("1.5").ast().getValue());
    Assertions.assertEquals(1, jsonata("1.0").ast().getValue());
    Assertions.assertEquals(10000000000L, jsonata("10000000000").ast().getValue());
    Assertions.assertTrue(jsonata("/ab/").ast().getValue() instanceof Pattern);
    Assertions.assertEquals(Boolean.TRUE, jsonata("true").ast().getValue());
  }

  @Test
  public void testBlockLastExpression() {
    AstNode root = jsonata("( $x := 1; { \"email\": E } )").ast();
    Assertions.assertEquals("block", root.getType());
    Assertions.assertEquals(2, root.getExpressions().size());
    Assertions.assertEquals("bind", root.getExpressions().get(0).getType());
    Assertions.assertEquals("{", root.getExpressions().get(1).getValue());
  }

  @Test
  public void testComputedKeys() {
    Assertions.assertEquals("variable", jsonata("{ $k: E }").ast().getObjectPairs().get(0).get(0).getType());
    Assertions.assertEquals("binary",
        jsonata("{ \"a\" & \"b\": 1 }").ast().getObjectPairs().get(0).get(0).getType());
  }

  @Test
  public void testPathSteps() {
    AstNode root = jsonata("a.b").ast();
    Assertions.assertEquals("path", root.getType());
    Assertions.assertEquals(2, root.getSteps().size());
    Assertions.assertEquals("b", root.getSteps().get(1).getValue());
  }

  @Test
  public void testReadOnly() {
    AstNode obj = jsonata("{ \"a\": 1 }").ast();
    Assertions.assertThrows(UnsupportedOperationException.class, () -> obj.getObjectPairs().add(null));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> obj.getObjectPairs().get(0).set(0, null));
    Assertions.assertThrows(UnsupportedOperationException.class,
        () -> jsonata("(1; 2)").ast().getExpressions().clear());
    Assertions.assertThrows(UnsupportedOperationException.class,
        () -> jsonata("a.b").ast().getSteps().remove(0));
    Assertions.assertEquals(2, jsonata("[1, 2]").ast().getExpressions().size());
  }

  @Test
  public void testWrapperEquality() {
    AstNode root = jsonata("1 + 2").ast();
    Assertions.assertEquals(root.getLhs(), root.getLhs());
    Assertions.assertEquals(root.getLhs().hashCode(), root.getLhs().hashCode());
    Assertions.assertNotEquals(root.getLhs(), root.getRhs());
  }

  @Test
  public void testParseError() {
    Assertions.assertThrows(JException.class, () -> jsonata("{ \"a\": "));
  }

  @Test
  public void testEvaluateAfterAst() {
    Jsonata expr = jsonata("{ \"sum\": 1 + 2 }");
    expr.ast().getObjectPairs();
    Assertions.assertEquals(Map.of("sum", 3), expr.evaluate(null));
  }

  @Test
  public void testRecoverModeErrorNodes() {
    Parser parser = Jsonata.getParser();
    parser.recover = true;
    Jsonata broken;
    try {
      broken = jsonata("1 +");
    } finally {
      parser.recover = false;
    }
    Assertions.assertNotNull(broken.getErrors());
    AstNode err = broken.ast().getRhs();
    Assertions.assertEquals("error", err.getType());
    Assertions.assertNull(err.getValue());
  }

  @Test
  public void testPlainObjectHasNoModifiers() {
    AstNode root = jsonata("{ \"email\": E }").ast();
    Assertions.assertNull(root.getGroup());
    Assertions.assertNull(root.getPredicate());
    Assertions.assertNull(root.getStages());
    Assertions.assertNull(root.getFocus());
    Assertions.assertNull(root.getIndex());
  }

  @Test
  public void testGroupModifier() {
    AstNode group = jsonata("{ \"email\": E }{ \"x\": 1 }").ast().getGroup();
    Assertions.assertNotNull(group);
    Assertions.assertEquals("x", group.getObjectPairs().get(0).get(0).getValue());
    Assertions.assertEquals("block", jsonata("({ \"email\": E }){ \"x\": 1 }").ast().getType());
    Assertions.assertNotNull(jsonata("({ \"email\": E }){ \"x\": 1 }").ast().getGroup());
  }

  @Test
  public void testPredicateModifier() {
    AstNode root = jsonata("{ \"email\": E }[false]").ast();
    Assertions.assertEquals(1, root.getPredicate().size());
    Assertions.assertEquals("filter", root.getPredicate().get(0).getType());
    Assertions.assertNull(root.getStages());
    Assertions.assertThrows(UnsupportedOperationException.class, () -> root.getPredicate().clear());
  }

  @Test
  public void testStagesOnPathStep() {
    AstNode step = jsonata("a.b[0]").ast().getSteps().get(1);
    Assertions.assertEquals(1, step.getStages().size());
    Assertions.assertNull(step.getPredicate());
    Assertions.assertThrows(UnsupportedOperationException.class, () -> step.getStages().clear());
  }

  @Test
  public void testPredicateOnFirstPathStep() {
    AstNode first = jsonata("$x[0].a").ast().getSteps().get(0);
    Assertions.assertEquals(1, first.getPredicate().size());
    Assertions.assertNull(first.getStages());
  }

  @Test
  public void testPositionIsEndOfToken() {
    Assertions.assertEquals(3, jsonata("\"s\"").ast().getPosition());
    Assertions.assertEquals(4, jsonata("/ab/").ast().getPosition());
  }

  @Test
  public void testFocusBinding() {
    Assertions.assertEquals("v", jsonata("{ \"email\": E }@$v").ast().getFocus());
    AstNode block = jsonata("({ \"email\": E })@$i").ast();
    Assertions.assertEquals("block", block.getType());
    Assertions.assertEquals("i", block.getFocus());
  }

  @Test
  public void testIndexBinding() {
    AstNode root = jsonata("{ \"email\": E }#$i").ast();
    Assertions.assertEquals("path", root.getType());
    Assertions.assertEquals("unary", root.getSteps().get(0).getType());
    Assertions.assertEquals("i", root.getSteps().get(0).getIndex());

    List<AstNode> stages = jsonata("a.b[0]#$i").ast().getSteps().get(1).getStages();
    Assertions.assertEquals("filter", stages.get(0).getType());
    Assertions.assertEquals("index", stages.get(1).getType());
    Assertions.assertEquals("i", stages.get(1).getValue());
    Assertions.assertNull(jsonata("a.b[0]#$i").ast().getSteps().get(1).getIndex());
  }
}
