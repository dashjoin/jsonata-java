/**
 * jsonata-java is the JSONata Java reference port
 * 
 * Copyright Dashjoin GmbH. https://dashjoin.com
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dashjoin.jsonata;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JException extends RuntimeException {

    private static final long serialVersionUID = -3354943281127831704L;
    
    String error;
    int location;
    Object current;
    Object expected;
    Object arg3;

    public JException(String error) {
        this(error, -1, null, null);
    }
    public JException(String error, int location) {
        this(error, location, null, null);
    }
    public JException(String error, int location, Object currentToken) {
        this(error, location, currentToken, null);
    }
    public JException(String error, int location, Object currentToken, Object expected) {
        this(null, error, location, currentToken, expected);
    }
    public JException(Throwable cause, String error, int location, Object currentToken, Object expected) {
        super(msg(error, location, currentToken, expected), cause);
        this.error = error; this.location = location;
        this.current = currentToken;
        this.expected = expected;
    }

    /**
     * For messages with three placeholders, the arguments are in the order of the placeholders
     */
    public JException(String error, int location, Object arg1, Object arg2, Object arg3) {
        super(msg(error, location, arg1, arg2, arg3, false));
        this.error = error; this.location = location;
        this.current = arg1;
        this.expected = arg2;
        this.arg3 = arg3;
    }

    /**
     * Signature errors do not know the name of the function, it is filled in by the caller.
     * Returns this exception, if there is nothing to fill in
     */
    JException withFunctionName(Object name) {
        if (name == null || expected != null || !("T0410".equals(error) || "T0411".equals(error) || "T0412".equals(error)))
            return this;
        JException named = new JException(error, location, current, name, arg3);
        named.setStackTrace(getStackTrace());
        return named;
    }

    /**
     * Returns the error code, i.e. S0201
     * @return
     */
    public String getError() {
        return error;
    }

    /**
     * Returns the error location (in characters)
     * @return
     */
    public int getLocation() {
        return location;
    }

    /**
     * Returns the current token
     * @return
     */
    public Object getCurrent() {
        return current;
    }

    /**
     * Returns the expected token
     * @return
     */
    public Object getExpected() {
        return expected;
    }

    /**
     * Returns the error message with error details in the text.
     * Example: Syntax error: ")" {code=S0201 position=3}
     * @return
     */
    public String getDetailedErrorMessage() {
        return msg(error, location, current, expected, arg3, true);
    }

    /**
     * Generate error message from given error code
     * Codes are defined in Jsonata.errorCodes
     * 
     * Fallback: if error code does not exist, return a generic message
     * 
     * @param error
     * @param location
     * @param arg1
     * @param arg2
     * @return
     */
    public static String msg(String error, int location, Object arg1, Object arg2) {
        return msg(error, location, arg1, arg2, false);
    }

    /**
     * Generate error message from given error code
     * Codes are defined in Jsonata.errorCodes
     * 
     * Fallback: if error code does not exist, return a generic message
     * 
     * @param error
     * @param location
     * @param arg1
     * @param arg2
     * @param details True = add error details as text, false = don't add details (use getters to retrieve details)
     * @return
     */
    public static String msg(String error, int location, Object arg1, Object arg2, boolean details) {
        return msg(error, location, arg1, arg2, null, details);
    }

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\{(\\w+)\\}\\}\\}|\\{\\{(\\w+)\\}\\}");

    /**
     * Like JSON.stringify in jsonata-js, never fails
     */
    private static String toJson(Object arg) {
        if (arg == null)
            return "undefined";
        StringBuilder sb = new StringBuilder();
        try {
            // Functions.string only adds the quotes within lists and maps
            if (!(arg instanceof String)) {
                Functions.string(sb, arg, false, "");
                return sb.length() > 0 ? sb.toString() : "function"; // functions have no JSON value
            }
        } catch (RuntimeException ex) {
            sb.setLength(0); // not a JSON value, e.g. Infinity
        }
        sb.append('"');
        Utils.quote(""+arg, sb);
        return sb.append('"').toString();
    }

    private static String msg(String error, int location, Object arg1, Object arg2, Object arg3, boolean details) {
        String message = Jsonata.errorCodes.get(error);

        if (message==null) {
            // unknown error code
            return "JSonataException "+error+
                (details ? " {code=unknown position="+location+" arg1="+arg1+" arg2="+arg2+"}" : "");
        }

        // like jsonata-js: {{{var}}} is replaced with the value, {{var}} with its JSON string.
        // The arguments are in the order of the placeholders
        Object[] args = { arg1, arg2, arg3 };
        int index = 0;
        Matcher m = PLACEHOLDER.matcher(message);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object arg = index < args.length ? args[index++] : null;
            m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) != null ? ""+arg : toJson(arg)));
        }
        String formatted = m.appendTail(sb).toString();
        if (details) {
            formatted = formatted + " {code="+error;
            if (location>=0)
                formatted += " position="+location;
            formatted += "}";
        }
        return formatted;
    }

    // Recover
    String type;
    List<Tokenizer.Token> remaining;
}
