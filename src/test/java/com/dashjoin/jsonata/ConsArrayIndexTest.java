package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * an array constructor followed by an index and a path step, e.g. [$p[a>0]][-1].a, must not throw
 * (jsonata-js returns undefined)
 */
public class ConsArrayIndexTest {

  @Test
  public void indexThenStep() {
    Assertions.assertNull(jsonata("($p := [{'a':1},{'a':2}]; [$p[a>0]][-1].a)").evaluate(null));
    Assertions.assertNull(jsonata("($p := [{'a':1},{'a':2}]; [$p[a=1]][-1].a)").evaluate(null));
    Assertions.assertNull(jsonata("[[{'a':1},{'a':2}][a=1]][-1].a").evaluate(null));
  }
}
