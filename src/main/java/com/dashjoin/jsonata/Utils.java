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

import java.math.BigInteger;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.dashjoin.jsonata.Jsonata.JFunction;
import com.dashjoin.jsonata.Jsonata.JFunctionCallable;

@SuppressWarnings({"rawtypes"})
public class Utils {
    public static boolean isNumeric(Object v) {
        if (v instanceof Long) return true;
        boolean isNum = false;
        if (v instanceof Number) {
            double d = ((Number)v).doubleValue();
            isNum = !Double.isNaN(d);
            if (isNum && !Double.isFinite(d)) {
                throw new JException("D1001", -1, v);
            }
        }
        return isNum;
    }

    /**
     * Number.isInteger of JavaScript: whole number of any type, e.g. also Double 3.0
     */
    static boolean isInteger(Object v) {
        return v instanceof Number && ((Number)v).doubleValue() % 1 == 0; // NaN for NaN and Infinity
    }

    public static boolean isArrayOfStrings(Object v) {
        boolean result = false;
        if (v instanceof Collection) {
            for (Object o : ((Collection)v))
                if (!(o instanceof String))
                    return false;
            return true;
        }
        return false;
    }
    public static boolean isArrayOfNumbers(Object v) {
        boolean result = false;
        if (v instanceof Collection) {
            for (Object o : ((Collection)v))
                if (!isNumeric(o))
                    return false;
            return true;
        }
        return false;
    }

    public static boolean isFunction(Object o) {
        return o instanceof JFunction || o instanceof JFunctionCallable;
    }

    static Object NONE = new Object();

    /**
     * Create an empty sequence to contain query results
     * @returns {Array} - empty sequence
     */
    public static List<Object> __createSequence() { return __createSequence(NONE); }

    public static List<Object> __createSequence(Object el) {
        JList<Object> sequence = new JList<>();
        sequence.sequence = true;
        if (el!=NONE) {
            sequence.add(el);
        }
        return sequence;
    }

    public static class JList<E> extends ArrayList<E> {
        public JList() { super(); }
        public JList(int capacity) { super(capacity); }
        public JList(Collection<? extends E> c) {
            super(c);
        }

        // Jsonata specific flags
        public boolean sequence;

        public boolean outerWrapper;

        public boolean tupleStream;

        public boolean keepSingleton;

        public boolean cons;

        protected int maxSize = Integer.MAX_VALUE;

        // Limit the max size of sequences
        public void setMaxSize(int _maxSize) {
            maxSize = _maxSize;
        }

        public int getMaxSize() {
            return maxSize;
        }

        @Override
        public boolean add(E e) {
            if (size()>=maxSize)
                throw new JException("D2015", -1, maxSize);
            return super.add(e);
        }

        @Override
        public boolean addAll(Collection<? extends E> c) {
            if (size()+c.size()>maxSize)
                throw new JException("D2015", -1, maxSize);
            return super.addAll(c);
        }
    }

    public static boolean isSequence(Object result) {
        return result instanceof JList && ((JList)result).sequence;
    }

    /**
     * List representing an int range [a,b]
     * Both sides are included. Read-only + immutable.
     * 
     * Used for late materialization of ranges.
     */
    public static class RangeList extends AbstractList<Number> {

        final long a, b;
        final int size;

        public RangeList(long left, long right) {
            assert(left<=right);
            assert(right-left < Integer.MAX_VALUE);
            a = left; b = right;
            size = (int) (b-a+1);
        }

        @Override
        public int size() {
            return size;
        }

        @Override
        public boolean addAll(Collection<? extends Number> c) {
            throw new UnsupportedOperationException("RangeList does not support 'addAll'");
        }

        @Override
        public Number get(int index) {
            if (index < size) {
                try {
                    return Utils.convertNumber( a + index );
                } catch (JException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
            throw new IndexOutOfBoundsException(index);
        }        
    }
     
    public static Number convertNumber(Number n) {
        // Use long if the number is not fractional
        if (!isNumeric(n)) return null;
        double value = n.doubleValue();
        long integral = n.longValue();
        // Long.MAX_VALUE rounds to 2^63 as a double. A saturated long conversion
        // can therefore compare equal even when the input is outside the long range.
        if (integral == value && (value < 0x1.0p63 || n instanceof Long)) {
            long l = integral;
            if (((int)l)==l)
                return (int)l;
            else
                return l;
        }
        return value;
    }

    public static void checkUrl(String str) {
      checkUrl(str, "encodeUrl");
    }

    /**
     * Throws D3140 if str contains an unpaired surrogate, like encodeURI of JavaScript
     */
    public static void checkUrl(String str, String functionName) {
      for (int i = 0; i < str.length(); i++) {
        char c = str.charAt(i);
        if (Character.isHighSurrogate(c) && i + 1 < str.length() && Character.isLowSurrogate(str.charAt(i + 1)))
          i++;
        else if (Character.isSurrogate(c))
          throw new JException("D3140", -1, functionName, str);
      }
    }

    /**
     * Converts all Java nulls inside the given map or list to {@link Jsonata#NULL_VALUE}.
     * This is the counterpart of {@link #convertNulls(Object)} for data entering the engine,
     * where Java null means undefined and NULL_VALUE means JSON null.
     *
     * If the given object itself is null, it is returned as is (undefined).
     * The given object is not modified, only maps and lists that contain a null are copied.
     *
     * @param val Object which might contain nulls
     * @return The object with nested nulls replaced with NULL_VALUE
     */
    @SuppressWarnings("unchecked")
    public static Object convertToNullValues(Object val) {
        if (val instanceof Map) {
            Map<Object, Object> map = (Map<Object, Object>)val;
            Map<Object, Object> copy = null;
            for (Entry<Object, Object> e : map.entrySet()) {
                Object v = e.getValue();
                Object l = v == null ? Jsonata.NULL_VALUE : convertToNullValues(v);
                if (l != v) {
                    if (copy == null)
                        copy = new LinkedHashMap<>(map);
                    copy.put(e.getKey(), l);
                }
            }
            return copy != null ? copy : map;
        }
        if (val instanceof RangeList)
            return val; // only contains numbers
        if (val instanceof List) {
            List<Object> list = (List<Object>)val;
            List<Object> copy = null;
            int i = 0;
            for (Object v : list) {
                Object l = v == null ? Jsonata.NULL_VALUE : convertToNullValues(v);
                if (l != v) {
                    if (copy == null) // clone keeps the flags of a JList
                        copy = list instanceof JList ? (List<Object>)((JList<Object>)list).clone() : new ArrayList<>(list);
                    copy.set(i, l);
                }
                i++;
            }
            return copy != null ? copy : list;
        }
        return val;
    }

    /**
     * Converts all occurrences of {@link Jsonata#NULL_VALUE} in the given object to null.
     *
     * The given object is not modified. Maps and lists that contain a NULL_VALUE
     * (directly or nested) are copied to a LinkedHashMap or ArrayList, respectively.
     * All other maps and lists are returned as is, so the result may share structure
     * with the input.
     *
     * @param val Result object which might contain NULL_VALUEs
     * @return The object with NULL_VALUEs replaced with null
     */
    @SuppressWarnings("unchecked")
    public static Object convertNulls(Object val) {
        if (val instanceof Map) {
            Map<String, Object> map = (Map<String, Object>)val;
            Map<String, Object> copy = null;
            for (Entry<String, Object> e : map.entrySet()) {
                Object l = convertNulls(e.getValue());
                if (l != e.getValue()) {
                    if (copy == null)
                        copy = new LinkedHashMap<>(map);
                    copy.put(e.getKey(), l);
                }
            }
            return copy != null ? copy : map;
        }
        if (val instanceof List) {
            List<Object> list = (List<Object>)val;
            List<Object> copy = null;
            for (int i=0; i<list.size(); i++) {
                Object l = convertNulls(list.get(i));
                if (l != list.get(i)) {
                    if (copy == null)
                        copy = new ArrayList<>(list);
                    copy.set(i, l);
                }
            }
            return copy != null ? copy : list;
        }
        return val != Jsonata.NULL_VALUE ? val : null;
    }

    /**
     * Compares two values like jsonata-js does. Numbers are equal if their values are equal,
     * regardless of the Java type (Integer, Long, Double, ...), also inside lists and maps.
     */
    public static boolean isDeepEqual(Object lhs, Object rhs) {
        if (lhs == rhs)
            return true;
        if (lhs instanceof Number && rhs instanceof Number)
            return ((Number)lhs).doubleValue() == ((Number)rhs).doubleValue();
        if (lhs instanceof List && rhs instanceof List) {
            if (((List<?>)lhs).size() != ((List<?>)rhs).size())
                return false;
            Iterator<?> r = ((List<?>)rhs).iterator();
            for (Object l : (List<?>)lhs)
                if (!isDeepEqual(l, r.next()))
                    return false;
            return true;
        }
        if (lhs instanceof Map && rhs instanceof Map) {
            Map<?, ?> r = (Map<?, ?>)rhs;
            if (((Map<?, ?>)lhs).size() != r.size())
                return false;
            for (Entry<?, ?> e : ((Map<?, ?>)lhs).entrySet())
                if (!r.containsKey(e.getKey()) || !isDeepEqual(e.getValue(), r.get(e.getKey())))
                    return false;
            return true;
        }
        return lhs != null && lhs.equals(rhs);
    }

    /**
     * Converts a value to a key for hash based collections, so that equal numbers have
     * the same key regardless of the Java type, also inside lists and maps.
     * Large integers (e.g. Long IDs) stay exact.
     */
    static Object toKey(Object val) {
        if (val instanceof Integer || val instanceof Long)
            return ((Number)val).longValue();
        if (val instanceof Number) {
            double d = ((Number)val).doubleValue();
            if (d % 1 == 0 && Math.abs(d) < 1L << 53)
                return (long)d;
            return val instanceof BigInteger ? val : (Object)d;
        }
        if (val instanceof List) {
            List<Object> res = new ArrayList<>(((List<?>)val).size());
            for (Object v : (List<?>)val)
                res.add(toKey(v));
            return res;
        }
        if (val instanceof Map) {
            Map<Object, Object> res = new HashMap<>();
            for (Entry<?, ?> e : ((Map<?, ?>)val).entrySet())
                res.put(e.getKey(), toKey(e.getValue()));
            return res;
        }
        return val;
    }

    /**
     * adapted from org.json.JSONObject https://github.com/stleary/JSON-java
     */
    public static void quote(String string, StringBuilder w) {
      char b;
      char c = 0;
      String hhhh;
      int i;
      int len = string.length();

      for (i = 0; i < len; i += 1) {
          b = c;
          c = string.charAt(i);
          switch (c) {
          case '\\':
          case '"':
              w.append('\\');
              w.append(c);
              break;
          /*
          case '/':
              if (b == '<') {
                  w.append('\\');
              }
              w.append(c);
              break;
          */
          case '\b':
              w.append("\\b");
              break;
          case '\t':
              w.append("\\t");
              break;
          case '\n':
              w.append("\\n");
              break;
          case '\f':
              w.append("\\f");
              break;
          case '\r':
              w.append("\\r");
              break;
          default:
              // like JSON.stringify: escape control characters and lone surrogates
              if (c < ' ' || (Character.isHighSurrogate(c) && (i + 1 == len || !Character.isLowSurrogate(string.charAt(i + 1))))
                      || (Character.isLowSurrogate(c) && !Character.isHighSurrogate(b))) {
                  w.append("\\u");
                  hhhh = Integer.toHexString(c);
                  w.append("0000", 0, 4 - hhhh.length());
                  w.append(hhhh);
              } else {
                  w.append(c);
              }
          }
      }
    }

    /**
     * version of Map.of(key, value) that allows value to be null
     */
    static Map mapOf(String key, Object value) {
        Map<String, Object> map = new HashMap<>();
        map.put(key, value);
        return map;
    }
    
    /**
     * called from Jsonata.compare() - aa and bb are either both strings or numbers
     * for numbers, compare doubleValue to avoid cast error when int is compared to double
     */
    @SuppressWarnings("unchecked")
    static int compareTo(Object aa, Object bb) {
        if (aa instanceof String)
            return ((Comparable)aa).compareTo(bb);
        else
            return Double.compare(((Number)aa).doubleValue(), ((Number)bb).doubleValue());
    }
}
