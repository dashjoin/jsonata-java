package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.dashjoin.jsonata.Jsonata.Fn0;

/**
 * Callbacks must be found no matter when and on which frame they are bound
 */
public class EvaluationCallbackTest {

    @Test
    public void callbacksBoundAfterAnEvaluationAreCalled() {
        var expr = jsonata("1 + 2");
        var frame = expr.createFrame();
        assertEquals(3, expr.evaluate(null, frame));

        var entries = new AtomicInteger();
        var exits = new AtomicInteger();
        frame.setEvaluateEntryCallback((e, input, env) -> entries.incrementAndGet());
        frame.setEvaluateExitCallback((e, input, env, result) -> exits.incrementAndGet());

        assertEquals(3, expr.evaluate(null, frame));
        // the sum and its two operands
        assertEquals(3, entries.get());
        assertEquals(3, exits.get());
    }

    @Test
    public void callbackBoundOnAParentFrameDuringTheEvaluationIsCalled() {
        var expr = jsonata("($start(); 1 + 2)");
        var entries = new AtomicInteger();
        var frame = expr.createFrame();
        Fn0<Object> start = () -> {
            expr.environment.setEvaluateEntryCallback((e, input, env) -> entries.incrementAndGet());
            return null;
        };
        frame.bind("start", start);

        assertEquals(3, expr.evaluate(null, frame));
        assertTrue(entries.get() >= 3, "entries after $start(): " + entries.get());
    }
}
