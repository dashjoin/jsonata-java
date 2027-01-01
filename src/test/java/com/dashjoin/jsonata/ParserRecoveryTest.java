package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class ParserRecoveryTest {
    @Test
    void collectsUnexpectedPrefixErrorsInAnOtherwiseUsableTree() {
        var recovered = recover("Account.Order[;0].Product");

        assertEquals("path", recovered.ast().getType());
        var error = (JException) recovered.getErrors().get(0);
        assertEquals("S0211", error.getError());
        assertEquals(';', error.getCurrent());
        assertEquals(15, error.getLocation());
        assertEquals(4, error.remaining.size());
        assertEquals(2, recovered.getErrors().size());
        assertEquals("S0202", ((JException) recovered.getErrors().get(1)).getError());
    }

    @Test
    void allowsInspectingAnIncompletePathButRejectsEvaluation() {
        var recovered = recover("Account.");

        assertEquals("path", recovered.ast().getType());
        AstNode step = recovered.ast().getSteps().get(1);
        assertEquals("error", step.getType());
        assertEquals("S0207", step.getError().getError());
        assertSame(recovered.getErrors().get(0), step.getError());
        assertEquals("S0500", assertThrows(JException.class, () -> recovered.evaluate(null)).getError());
    }

    @Test
    void missingClosingBracketCollectsMultipleErrors() {
        var recovered = recover("Account[");

        assertEquals("path", recovered.ast().getType());
        assertEquals(2, recovered.getErrors().size());
        assertEquals("S0203", ((JException) recovered.getErrors().get(0)).getError());
        assertEquals("S0207", ((JException) recovered.getErrors().get(1)).getError());
    }

    @Test
    void retainsThePartialPathForTrailingTokensAndSortErrors() {
        var trailing = recover("Account.Order[0].Product;");
        assertEquals("path", trailing.ast().getType());
        assertEquals(List.of("S0201"), errorCodes(trailing));

        var mismatched = recover("Account.Order[0;].Product");
        assertEquals("path", mismatched.ast().getType());
        assertEquals(List.of("S0202"), errorCodes(mismatched));

        var invalidSort = recover("$inputSource[0].UnstructuredAnswers^()[0].Text");
        assertEquals("path", invalidSort.ast().getType());
        assertEquals(List.of("S0211", "S0203", "S0203", "S0207"), errorCodes(invalidSort));
    }

    @Test
    void recoveryKeepsStrictAndValidParsesIndependent() {
        var recovered = recover("Account.");
        assertEquals(1, recovered.getErrors().size());

        assertEquals("S0207", assertThrows(JException.class, () -> jsonata("Account.")).getError());
        var strict = Jsonata.Options.builder().recover(false).build();
        assertEquals("S0207", assertThrows(JException.class, () -> jsonata("Account.", strict)).getError());

        var valid = recover("1 + 1");
        assertNull(valid.getErrors());
        assertEquals(2, valid.evaluate(null));
        assertEquals("S0211", assertThrows(JException.class, () -> jsonata(";")).getError());
        assertNull(valid.ast().getError());
        assertEquals(1, recovered.getErrors().size());
    }

    private List<String> errorCodes(Jsonata expression) {
        return expression.getErrors().stream()
                .map(error -> ((JException) error).getError())
                .collect(Collectors.toList());
    }

    private Jsonata recover(String expression) {
        return jsonata(expression, Jsonata.Options.builder().recover(true).build());
    }
}
