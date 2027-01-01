package com.dashjoin.jsonata;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Read-only view of a node of a parsed JSONata expression, as returned by {@link Jsonata#ast()}.
 *
 * <p><b>Experimental:</b> node types and tree shape follow jsonata-js internals and may change in any
 * release.
 *
 * <p>Notes on the tree:
 * <ul>
 * <li>{@link #getValue()} is a {@code String}, an {@code Integer}, {@code Long} or {@code Double} (integral
 * numbers such as {@code 1.0} or {@code 1e3} come back as {@code Integer} or {@code Long}), a {@code Boolean},
 * a {@link java.util.regex.Pattern} or {@code null}. Operators are always returned as {@code String}.</li>
 * <li>{@link #getType()} may be {@code null} (for example on a group node) and {@link #getPosition()} may be 0
 * (for example on paths).</li>
 * <li>The view is partial: filter contents, the parts of a condition, function procedures and arguments, the
 * operand of a unary minus and sort terms are not exposed.</li>
 * <li>A filter {@code [...]} applied to a step of an existing path is listed in {@link #getStages()} of that
 * step; otherwise, including on a node that becomes the first step of a path (as {@code $x} in
 * {@code $x[0].a}), it is listed in {@link #getPredicate()}. Check both.</li>
 * <li>If the parser ran in recover mode and
 * {@link Jsonata#getErrors()} is not {@code null}, the tree may contain nodes of type {@code error}.</li>
 * </ul>
 *
 * <p>Two {@code AstNode} instances are equal when they wrap the same node.
 */
public final class AstNode {

    private final Parser.Symbol symbol;

    AstNode(Parser.Symbol symbol) {
        this.symbol = symbol;
    }

    static AstNode wrap(Parser.Symbol symbol) {
        return symbol == null ? null : new AstNode(symbol);
    }

    static List<AstNode> wrapAll(List<Parser.Symbol> symbols) {
        if (symbols == null)
            return null;
        List<AstNode> res = new ArrayList<>(symbols.size());
        for (Parser.Symbol s : symbols)
            res.add(wrap(s));
        return Collections.unmodifiableList(res);
    }

    /**
     * The node type, for example {@code path}, {@code name}, {@code string}, {@code number}, {@code binary},
     * {@code unary}, {@code block} or {@code variable}.
     *
     * @return the node type, may be {@code null}
     */
    public String getType() {
        return symbol.type;
    }

    /**
     * The node value, for example the operator of a {@code binary} or {@code unary} node (<code>"{"</code> for an
     * object constructor, {@code "["} for an array constructor), the name of a {@code name} or
     * {@code variable} node, or the literal of a {@code string}, {@code number}, {@code value} or
     * {@code regex} node.
     *
     * @return the node value, may be {@code null}
     */
    public Object getValue() {
        return symbol.value instanceof Character ? symbol.value.toString() : symbol.value;
    }

    /**
     * The position of the node in the expression string: the offset just past the node's token (for example 3
     * for {@code "s"} and for the {@code +} in {@code 1 + 2}).
     *
     * @return the position, may be 0 for nodes the parser does not position
     */
    public int getPosition() {
        return symbol.position;
    }

    /**
     * The syntax error recorded for this node when parsing in recover mode.
     * @return the syntax error, or {@code null} for an ordinary syntax node
     */
    public JException getError() {
        return symbol.error;
    }

    /**
     * The left operand of a {@code binary} or {@code bind} node.
     *
     * @return the left operand, or {@code null}
     */
    public AstNode getLhs() {
        return wrap(symbol.lhs);
    }

    /**
     * The right operand of a {@code binary} or {@code bind} node.
     *
     * @return the right operand, or {@code null}
     */
    public AstNode getRhs() {
        return wrap(symbol.rhs);
    }

    /**
     * The key/value pairs of an object constructor ({@code unary} node with value <code>"{"</code>) or of a group
     * node. Each pair is a list of two nodes, the key at index 0 and the value at index 1. A literal key is a
     * node of type {@code string}.
     *
     * @return unmodifiable list of pairs, or {@code null} if the node has none
     */
    public List<List<AstNode>> getObjectPairs() {
        if (symbol.lhsObject == null)
            return null;
        List<List<AstNode>> res = new ArrayList<>(symbol.lhsObject.size());
        for (Parser.Symbol[] pair : symbol.lhsObject)
            res.add(Collections.unmodifiableList(Arrays.asList(wrap(pair[0]), wrap(pair[1]))));
        return Collections.unmodifiableList(res);
    }

    /**
     * The expressions of a {@code block} node, or the items of an array constructor ({@code unary} node with
     * value {@code "["}).
     *
     * @return unmodifiable list of expressions, or {@code null}
     */
    public List<AstNode> getExpressions() {
        return wrapAll(symbol.expressions);
    }

    /**
     * The steps of a {@code path} node.
     *
     * @return unmodifiable list of steps, or {@code null}
     */
    public List<AstNode> getSteps() {
        return wrapAll(symbol.steps);
    }

    /**
     * The group-by modifier {@code {...}} attached to this node, for example in {@code Account{ "x": 1 }}. Its
     * key/value pairs are available via {@link #getObjectPairs()}.
     *
     * @return the group node, or {@code null}
     */
    public AstNode getGroup() {
        return wrap(symbol.group);
    }

    /**
     * The filters {@code [...]} attached to this node when it is not a later step of a path (see the class
     * notes). Each entry is a node of type {@code filter}.
     *
     * @return unmodifiable list of filters, or {@code null}
     */
    public List<AstNode> getPredicate() {
        return wrapAll(symbol.predicate);
    }

    /**
     * The stages attached to a later step of a path: filters {@code [...]} (type {@code filter}) and index bindings
     * {@code #$i} that follow a filter (type {@code index}, the variable name as value).
     *
     * @return unmodifiable list of stages, or {@code null}
     */
    public List<AstNode> getStages() {
        return wrapAll(symbol.stages);
    }

    /**
     * The variable name of a focus binding {@code @$v} on this node, without the {@code $}.
     *
     * @return the variable name, or {@code null}
     */
    public String getFocus() {
        return symbol.focus instanceof String ? (String) symbol.focus : null;
    }

    /**
     * The variable name of an index binding {@code #$i} on this node, without the {@code $}. On a step that
     * already has stages the binding is an {@code index} stage instead (see {@link #getStages()}) and this
     * returns {@code null}.
     *
     * @return the variable name, or {@code null}
     */
    public String getIndex() {
        return symbol.index instanceof String ? (String) symbol.index : null;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AstNode && ((AstNode) obj).symbol == symbol;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(symbol);
    }
}
