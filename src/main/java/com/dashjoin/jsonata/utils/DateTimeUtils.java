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

// Derived from original JSONata4Java DateTimeUtils code under this license:
/*
 * (c) Copyright 2018, 2019 IBM Corporation
 * 1 New Orchard Road, 
 * Armonk, New York, 10504-1722
 * United States
 * +1 914 499 1900
 * support: Nathaniel Mills wnm3@us.ibm.com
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
 *
 */
package com.dashjoin.jsonata.utils;
//package com.api.jsonata4java.expressions.utils;

import java.io.Serializable;
import java.math.BigInteger;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.Vector;
import java.util.stream.Collectors;
// import org.apache.commons.lang3.ArrayUtils;
// import org.apache.commons.lang3.StringUtils;
// import org.apache.commons.lang3.tuple.ImmutablePair;
// import org.apache.commons.lang3.tuple.Pair;

import com.dashjoin.jsonata.Functions;
import com.dashjoin.jsonata.JException;

public class DateTimeUtils implements Serializable {

    private static final long serialVersionUID = 365963860104380193L;

    private static String[] few = {
        "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
        "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
    };
    private static String[] ordinals = {
        "Zeroth", "First", "Second", "Third", "Fourth", "Fifth", "Sixth", "Seventh", "Eighth", "Ninth", "Tenth",
        "Eleventh", "Twelfth", "Thirteenth", "Fourteenth", "Fifteenth", "Sixteenth", "Seventeenth", "Eighteenth", "Nineteenth"
    };
    private static String[] decades = {
        "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety", "Hundred"
    };
    private static String[] magnitudes = {
        "Thousand", "Million", "Billion", "Trillion"
    };

    public static String numberToWords(long value, boolean ordinal) {
        return lookup(value, false, ordinal);
    }

    // For numbers of any size
    private static String lookup(BigInteger num, boolean prev, boolean ord) {
        if (num.bitLength() < Long.SIZE) {
            return lookup(num.longValue(), prev, ord);
        }
        BigInteger[] parts = num.divideAndRemainder(BigInteger.TEN.pow(3 * magnitudes.length));
        String words = (prev ? ", " : "") + lookup(parts[0], false, false) + " " + magnitudes[magnitudes.length - 1];
        if (parts[1].signum() > 0) {
            words += lookup(parts[1], true, ord);
        } else if (ord) {
            words += "th";
        }
        return words;
    }

    private static String lookup(long num, boolean prev, boolean ord) {
        String words = "";
        if (num <= 19) {
            words = (prev ? " and " : "") + (ord ? ordinals[(int)num] : few[(int)num]);
        } else if (num < 100) {
            int tens = (int)num / 10;
            int remainder = (int)num % 10;
            words = (prev ? " and " : "") + decades[tens - 2];
            if (remainder > 0) {
                words += "-" + lookup(remainder, false, ord);
            } else if (ord) {
                words = words.substring(0, words.length() - 1) + "ieth";
            }
        } else if (num < 1000) {
            int hundreds = (int)num / 100;
            int remainder = (int)num % 100;
            words = (prev ? ", " : "") + few[hundreds] + " Hundred";
            if (remainder > 0) {
                words += lookup(remainder, true, ord);
            } else if (ord) {
                words += "th";
            }
        } else {
            int mag = (int) Math.floor(Math.log10(num) / 3);
            if (mag > magnitudes.length) {
                mag = magnitudes.length; // the largest word
            }
            long factor = (long)Math.pow(10, mag * 3);
            int mant = (int) Math.floor(num / factor);
            long remainder = num - mant * factor;
            words = (prev ? ", " : "") + lookup(mant, false, false) + " " + magnitudes[mag - 1];
            if (remainder > 0) {
                words += lookup(remainder, true, ord);
            } else if (ord) {
                words += "th";
            }
        }
        return words;
    }

    private static Map<String, Integer> wordValues = new HashMap<>();
    static {
        for (int i = 0; i < few.length; i++) {
            wordValues.put(few[i].toLowerCase(Locale.ROOT), i);
        }
        for (int i = 0; i < ordinals.length; i++) {
            wordValues.put(ordinals[i].toLowerCase(Locale.ROOT), i);
        }
        for (int i = 0; i < decades.length; i++) {
            String lword = decades[i].toLowerCase(Locale.ROOT);
            wordValues.put(lword, (i + 2) * 10);
            wordValues.put(lword.substring(0, lword.length() - 1) + "ieth", wordValues.get(lword));
        }
        wordValues.put("hundredth", 100);
        wordValues.put("hundreth", 100);
        for (int i = 0; i < magnitudes.length; i++) {
            String lword = magnitudes[i].toLowerCase(Locale.ROOT);
            int val = (int) Math.pow(10, (i + 1) * 3);
            wordValues.put(lword, val);
            wordValues.put(lword + "th", val);
        }
    }

    private static Map<String, Long> wordValuesLong = new HashMap<>();
    static {
        for (int i = 0; i < few.length; i++) {
          wordValuesLong.put(few[i].toLowerCase(Locale.ROOT), (long)i);
        }
        for (int i = 0; i < ordinals.length; i++) {
          wordValuesLong.put(ordinals[i].toLowerCase(Locale.ROOT), (long)i);
        }
        for (int i = 0; i < decades.length; i++) {
            String lword = decades[i].toLowerCase(Locale.ROOT);
            wordValuesLong.put(lword, (long)(i + 2) * 10);
            wordValuesLong.put(lword.substring(0, lword.length() - 1) + "ieth", wordValuesLong.get(lword));
        }
        wordValuesLong.put("hundredth", (long)100);
        wordValuesLong.put("hundreth", (long)100);
        for (int i = 0; i < magnitudes.length; i++) {
            String lword = magnitudes[i].toLowerCase(Locale.ROOT);
            long val = (long) Math.pow(10, (i + 1) * 3);
            wordValuesLong.put(lword, val);
            wordValuesLong.put(lword + "th", val);
        }
    }

    /**
     * Replaces the whitespace that \s only matches in JavaScript, such as a non-breaking space, by a space
     */
    public static String normalizeSpaces(String text) {
        return text.replaceAll("[\\u00a0\\u1680\\u2000-\\u200a\\u2028\\u2029\\u202f\\u205f\\u3000\\ufeff]", " ");
    }

    /**
     * The value of a number in words. A number too large for an int gives Integer.MAX_VALUE.
     */
    public static int wordsToNumber(String text) {
        return (int) wordsToDouble(text);
    }

    /**
     * long version of above, for numbers that fit in a long
     */
    public static long wordsToLong(String text) {
      String[] parts = text.split(",\\s|\\sand\\s|[\\s\\-]");
      Long[] values = new Long[parts.length];
      for (int i = 0; i < parts.length; i++) {
          values[i] = wordValuesLong.get(parts[i]);
      }
      Stack<Long> segs = new Stack<>();
      segs.push((long)0);
      for (Long value : values) {
          if (value < 100) {
              Long top = segs.pop();
              if (top >= 1000) {
                  segs.push(top);
                  top = (long)0;
              }
              segs.push(top + value);
          } else {
              segs.push(segs.pop() * value);
          }
      }
      return segs.stream().mapToLong(i -> i.longValue()).sum();
  }

    /**
     * double version of above, for numbers of any size
     */
    public static double wordsToDouble(String text) {
      String[] parts = normalizeSpaces(text).split(",\\s|\\sand\\s|[\\s\\-]");
      Long[] values = new Long[parts.length];
      for (int i = 0; i < parts.length; i++) {
          values[i] = wordValuesLong.get(parts[i]);
      }
      Stack<Double> segs = new Stack<>();
      segs.push(0d);
      for (Long value : values) {
          if (value < 100) {
              Double top = segs.pop();
              if (top >= 1000) {
                  segs.push(top);
                  top = 0d;
              }
              segs.push(top + value);
          } else {
              segs.push(segs.pop() * value);
          }
      }
      return segs.stream().mapToDouble(i -> i).sum();
  }

    private static class RomanNumeral {

        private int value;
        private String letters;

        public RomanNumeral(int value, String letters) {
            this.value = value;
            this.letters = letters;
        }

        public int getValue() {
            return this.value;
        }

        public String getLetters() {
            return this.letters;
        }
    }

    // The largest number formatted in Roman numerals, as in the jsonata-js reference.
    // Larger numbers are formatted with digits.
    private static final BigInteger MAX_ROMAN = BigInteger.valueOf(10_000_000);

    private static RomanNumeral[] romanNumerals = {
        new RomanNumeral(1000, "m"),
        new RomanNumeral(900, "cm"),
        new RomanNumeral(500, "d"),
        new RomanNumeral(400, "cd"),
        new RomanNumeral(100, "c"),
        new RomanNumeral(90, "xc"),
        new RomanNumeral(50, "l"),
        new RomanNumeral(40, "xl"),
        new RomanNumeral(10, "x"),
        new RomanNumeral(9, "ix"),
        new RomanNumeral(5, "v"),
        new RomanNumeral(4, "iv"),
        new RomanNumeral(1, "i")
    };

    private static Map<String, Integer> romanValues = createRomanValues();

    private static Map<String, Integer> createRomanValues() {
        Map<String, Integer> values = new HashMap<>();
        values.put("M", 1000);
        values.put("D", 500);
        values.put("C", 100);
        values.put("L", 50);
        values.put("X", 10);
        values.put("V", 5);
        values.put("I", 1);
        return values;
    }

    private static String decimalToRoman(int value) {
        StringBuilder roman = new StringBuilder();
        for (RomanNumeral numeral : romanNumerals) {
            for (; value >= numeral.getValue(); value -= numeral.getValue()) {
                roman.append(numeral.getLetters());
            }
        }
        return roman.toString();
    }

    public static int romanToDecimal(String roman) {
        int decimal = 0;
        int max = 1;
        for (int i = roman.length() - 1; i >= 0; i--) {
            String digit = Character.toString(roman.charAt(i));
            int value = romanValues.get(digit);
            if (value < max) {
                decimal -= value;
            } else {
                max = value;
                decimal += value;
            }
        }
        return decimal;
    }

    // Uses double, like the jsonata-js reference, for numbers of any size
    private static String decimalToLetters(double value, String aChar) {
        Vector<String> letters = new Vector<>();
        char aCode = aChar.charAt(0);
        while (value > 0) {
            letters.insertElementAt(Character.toString((char) ((value - 1) % 26 + aCode)), 0);
            value = Math.floor((value - 1) / 26);
        }
        return letters.stream().reduce("", (a, b) -> a + b);
    }

    /**
     * exact version of above, for numbers too large for a double
     */
    private static String decimalToLetters(BigInteger value, String aChar) {
        StringBuilder letters = new StringBuilder();
        char aCode = aChar.charAt(0);
        while (value.signum() > 0) {
            BigInteger[] result = value.subtract(BigInteger.ONE).divideAndRemainder(BigInteger.valueOf(26));
            letters.append((char) (result[1].intValue() + aCode));
            value = result[0];
        }
        return letters.reverse().toString();
    }

    public static String formatInteger(long value, String picture) {
        return formatInteger(BigInteger.valueOf(value), picture);
    }

    public static String formatInteger(BigInteger value, String picture) {
        Format format = analyseIntegerPicture(picture);
        return formatInteger(value, format);
    }

    enum formats {

            DECIMAL("decimal"), LETTERS("letters"), ROMAN("roman"), WORDS("words"), SEQUENCE("sequence");

        public String value;

        private formats(String value) {
            this.value = value;
        }
    }

    enum tcase {

            UPPER("upper"), LOWER("lower"), TITLE("title");

        public String value;

        private tcase(String value) {
            this.value = value;
        }
    }

    private static class Format {

        @SuppressWarnings("unused")
        public String type = "integer";
        public formats primary = formats.DECIMAL;
        public tcase case_type = tcase.LOWER;
        public boolean ordinal = false;
        public int zeroCode = 0;
        public int mandatoryDigits = 0;
        public int optionalDigits = 0;
        public int parseWidth = 0; // for parsing: the number of digits if directly followed by another number, or else 0
        public boolean regular = false;
        public Vector<GroupingSeparator> groupingSeparators = new Vector<>();
        public String token;
    }

    private static class GroupingSeparator {

        public int position;
        public String character;

        public GroupingSeparator(int position, String character) {
            this.position = position;
            this.character = character;
        }
    }

    private static Map<String, String> suffix123 = createSuffixMap();

    private static Map<String, String> createSuffixMap() {
        Map<String, String> suffix = new HashMap<>();
        suffix.put("1", "st");
        suffix.put("2", "nd");
        suffix.put("3", "rd");
        return suffix;
    }

    private static String formatInteger(long value, Format format) {
        return formatInteger(BigInteger.valueOf(value), format);
    }

    private static String formatInteger(BigInteger value, Format format) {
        String formattedInteger = "";
        boolean negative = value.signum() < 0;
        value = value.abs();
        switch (format.primary) {
            case LETTERS:
                String firstLetter = format.case_type == tcase.UPPER ? "A" : "a";
                formattedInteger = Double.isInfinite(value.doubleValue())
                    ? decimalToLetters(value, firstLetter)
                    : decimalToLetters(value.doubleValue(), firstLetter);
                break;
            case ROMAN:
                if (value.compareTo(MAX_ROMAN) > 0) {
                    formattedInteger = value.toString();
                    break;
                }
                formattedInteger = decimalToRoman(value.intValue());
                if (format.case_type == tcase.UPPER) {
                    formattedInteger = formattedInteger.toUpperCase(Locale.ROOT);
                }
                break;
            case WORDS:
                formattedInteger = lookup(value, false, format.ordinal);
                if (format.case_type == tcase.UPPER) {
                    formattedInteger = formattedInteger.toUpperCase(Locale.ROOT);
                } else if (format.case_type == tcase.LOWER) {
                    formattedInteger = formattedInteger.toLowerCase(Locale.ROOT);
                }
                break;
            case DECIMAL:
                formattedInteger = value.toString();
                int padLength = format.mandatoryDigits - formattedInteger.length();
                if (padLength > 0) {
                    formattedInteger = Functions.leftPad(formattedInteger, format.mandatoryDigits, "0");
                }
                if (format.zeroCode != 0x30) {
                    char[] chars = formattedInteger.toCharArray();
                    for (int i = 0; i < chars.length; i++) {
                        chars[i] = (char) (chars[i] + format.zeroCode - 0x30);
                    }
                    formattedInteger = new String(chars);
                }
                if (format.regular) {
                    int n = (formattedInteger.length() - 1) / format.groupingSeparators.elementAt(0).position;
                    for (int i = n; i > 0; i--) {
                        int pos = formattedInteger.length() - i * format.groupingSeparators.elementAt(0).position;
                        formattedInteger = formattedInteger.substring(0, pos) + format.groupingSeparators.elementAt(0).character + formattedInteger.substring(pos);
                    }
                } else {
                    Collections.reverse(format.groupingSeparators);
                    for (GroupingSeparator separator : format.groupingSeparators) {
                        int pos = formattedInteger.length() - separator.position;
                        if (pos <= 0) {
                            continue; // no digits before the separator
                        }
                        formattedInteger = formattedInteger.substring(0, pos) + separator.character + formattedInteger.substring(pos);
                    }
                }

                if (format.ordinal) {
                    String lastDigit = formattedInteger.substring(formattedInteger.length() - 1);
                    String suffix = suffix123.get(lastDigit);
                    if (suffix == null || (formattedInteger.length() > 1 && formattedInteger.charAt(formattedInteger.length() - 2) == '1')) {
                        suffix = "th";
                    }
                    formattedInteger += suffix;
                }
                break;
            case SEQUENCE:
                throw new JException("D3130", -1, format.token);
        }
        if (negative) {
            formattedInteger = "-" + formattedInteger;
        }

        return formattedInteger;
    }

    private static int[] decimalGroups = {
        0x30, 0x0660, 0x06F0, 0x07C0, 0x0966, 0x09E6, 0x0A66, 0x0AE6, 0x0B66, 0x0BE6, 0x0C66, 0x0CE6, 0x0D66, 0x0DE6, 0x0E50, 0x0ED0, 0x0F20, 0x1040, 0x1090, 0x17E0, 0x1810,
        0x1946, 0x19D0, 0x1A80, 0x1A90, 0x1B50, 0x1BB0, 0x1C40, 0x1C50, 0xA620, 0xA8D0, 0xA900, 0xA9D0, 0xA9F0, 0xAA50, 0xABF0, 0xFF10
    };

    @SuppressWarnings("unused")
    private static Format analyseIntegerPicture(String picture) {
        Format format = new Format();
        String primaryFormat, formatModifier;
        int semicolon = picture.lastIndexOf(";");
        if (semicolon == -1) {
            primaryFormat = picture;
        } else {
            primaryFormat = picture.substring(0, semicolon);
            formatModifier = picture.substring(semicolon + 1);
            if (formatModifier.startsWith("o")) {
                format.ordinal = true;
            }
        }

        switch (primaryFormat) {
            case "A":
                format.case_type = tcase.UPPER;
            case "a":
                format.primary = formats.LETTERS;
                break;
            case "I":
                format.case_type = tcase.UPPER;
            case "i":
                format.primary = formats.ROMAN;
                break;
            case "W":
                format.case_type = tcase.UPPER;
                format.primary = formats.WORDS;
                break;
            case "Ww":
                format.case_type = tcase.TITLE;
                format.primary = formats.WORDS;
                break;
            case "w":
                format.primary = formats.WORDS;
                break;
            default: {
                Integer zeroCode = null;
                int mandatoryDigits = 0;
                int optionalDigits = 0;
                Vector<GroupingSeparator> groupingSeparators = new Vector<>();
                int separatorPosition = 0;
                char[] formatCodepoints = primaryFormat.toCharArray();
                //ArrayUtils.reverse(formatCodepoints);
                for (int ix = formatCodepoints.length-1; ix >= 0; ix--) {
                    char codePoint = formatCodepoints[ix];
                    boolean digit = false;
                    for (int i = 0; i < decimalGroups.length; i++) {
                        int group = decimalGroups[i];
                        if (codePoint >= group && codePoint <= group + 9) {
                            digit = true;
                            mandatoryDigits++;
                            separatorPosition++;
                            if (zeroCode == null) {
                                zeroCode = group;
                            } else if (group != zeroCode) {
                                throw new JException("D3131", -1);
                            }
                            break;
                        }
                    }
                    if (!digit) {
                        if (codePoint == 0x23) {
                            separatorPosition++;
                            optionalDigits++;
                        } else {
                            groupingSeparators.add(new GroupingSeparator(separatorPosition, Character.toString(codePoint)));
                        }
                    }
                }
                if (mandatoryDigits > 0) {
                    format.primary = formats.DECIMAL;
                    format.zeroCode = zeroCode;
                    format.mandatoryDigits = mandatoryDigits;
                    format.optionalDigits = optionalDigits;

                    int regular = getRegularRepeat(groupingSeparators);
                    if (regular > 0) {
                        format.regular = true;
                        format.groupingSeparators.add(new GroupingSeparator(regular, groupingSeparators.elementAt(0).character));
                    } else {
                        format.regular = false;
                        format.groupingSeparators = groupingSeparators;
                    }
                } else {
                    format.primary = formats.SEQUENCE;
                    format.token = primaryFormat;
                }
            }

        }

        return format;
    }

    private static int getRegularRepeat(Vector<GroupingSeparator> separators) {
        if (separators.size() == 0) {
            return 0;
        }

        String sepChar = separators.elementAt(0).character;
        for (int i = 1; i < separators.size(); i++) {
            if (!separators.elementAt(i).character.equals(sepChar)) {
                return 0;
            }
        }

        List<Integer> indexes = separators.stream().map(seperator -> seperator.position).collect(Collectors.toList());
        int factor = indexes.stream()
            .reduce((a, b) -> BigInteger.valueOf(a).gcd(BigInteger.valueOf(b)).intValue())
            .get();
        Set<Integer> positions = new HashSet<>(indexes);
        for (int index = 1; index <= indexes.size(); index++) {
            if (!positions.contains(index * factor)) {
                return 0;
            }
        }
        return factor;
    }

    private static Map<Character, String> defaultPresentationModifiers = createDefaultPresentationModifiers();

    private static Map<Character, String> createDefaultPresentationModifiers() {
        Map<Character, String> map = new HashMap<>();
        map.put('Y', "1");
        map.put('M', "1");
        map.put('D', "1");
        map.put('d', "1");
        map.put('F', "n");
        map.put('W', "1");
        map.put('w', "1");
        map.put('X', "1");
        map.put('x', "1");
        map.put('H', "1");
        map.put('h', "1");
        map.put('P', "n");
        map.put('m', "01");
        map.put('s', "01");
        map.put('f', "1");
        map.put('Z', "01:01");
        map.put('z', "01:01");
        map.put('C', "n");
        map.put('E', "n");
        return map;
    }

    private static class PictureFormat {

        @SuppressWarnings("unused")
        String type;
        Vector<SpecPart> parts = new Vector<>();

        public PictureFormat(String type) {
            this.type = type;
        }

        public void addLiteral(String picture, int start, int end) {
            if (end > start) {
                String literal = picture.substring(start, end);
                literal = literal.replace("]]", "]");
                parts.add(new SpecPart("literal", literal));
            }
        }
    }

    private static class Pair<A,B> {
        private A a; private B b;
        Pair(A a, B b) { this.a=a; this.b=b; }
        A getLeft() { return a; }
        B getRight() { return b; }
    }

    private static class SpecPart {

        String type;
        String value;
        char component;
        Pair<Integer, Integer> width;
        String presentation1;
        Character presentation2;
        boolean ordinal = false;
        public tcase names;
        public Format integerFormat;
        public int n;

        public SpecPart(String type, String value) {
            this.type = type;
            this.value = value;
        }

        public SpecPart(String type, char component) {
            this.type = type;
            this.component = component;
        }
    }

    private static PictureFormat analyseDateTimePicture(String picture) {
        PictureFormat format = new PictureFormat("datetime");
        int start = 0, pos = 0;
        while (pos < picture.length()) {
            if (picture.charAt(pos) == '[') {
                //check it's not a doubled [[
                if (picture.startsWith("[", pos + 1)) {
                    //literal [
                    format.addLiteral(picture, start, pos);
                    format.parts.add(new SpecPart("literal", "["));
                    pos += 2;
                    start = pos;
                    continue;
                }
                format.addLiteral(picture, start, pos);
                start = pos;
                pos = picture.indexOf("]", start);
                if (pos == -1) {
                    throw new JException("D3135", -1);
                }
                String marker = picture.substring(start + 1, pos);
                marker = String.join("", normalizeSpaces(marker).split("\\s+"));
                if (marker.isEmpty()) {
                    throw new JException("D3132", -1, "");
                }
                SpecPart def = new SpecPart("marker", marker.charAt(0));
                int comma = marker.lastIndexOf(",");
                String presMod;
                if (comma != -1) {
                    String widthMod = marker.substring(comma + 1);
                    int dash = widthMod.indexOf("-");
                    String min, max = null;
                    if (dash == -1) {
                        min = widthMod;
                    } else {
                        min = widthMod.substring(0, dash);
                        max = widthMod.substring(dash + 1);
                    }
                    def.width = new Pair<Integer, Integer>(parseWidth(min), parseWidth(max));
                    presMod = marker.substring(1, comma);
                } else {
                    presMod = marker.substring(1);
                }
                if (presMod.length() == 1) {
                    def.presentation1 = presMod;
                } else if (presMod.length() > 1) {
                    char lastChar = presMod.charAt(presMod.length() - 1);
                    if ("atco".indexOf(lastChar) != -1) {
                        def.presentation2 = lastChar;
                        if (lastChar == 'o') {
                            def.ordinal = true;
                        }
                        def.presentation1 = presMod.substring(0, presMod.length() - 1);
                    } else {
                        def.presentation1 = presMod;
                    }
                } else {
                    def.presentation1 = defaultPresentationModifiers.get(def.component);
                }
                if (def.presentation1 == null) {
                    throw new JException("D3132", -1, def.component);
                }
                if (def.presentation1.charAt(0) == 'n') {
                    def.names = tcase.LOWER;
                } else if (def.presentation1.charAt(0) == 'N') {
                    if (def.presentation1.length() > 1 && def.presentation1.charAt(1) == 'n') {
                        def.names = tcase.TITLE;
                    } else {
                        def.names = tcase.UPPER;
                    }
                } else if ("YMDdFWwXxHhmsf".indexOf(def.component) != -1) {
                    String integerPattern = def.presentation1;
                    if (def.presentation2 != null) {
                        integerPattern += ";" + def.presentation2;
                    }
                    def.integerFormat = analyseIntegerPicture(integerPattern);
                    def.integerFormat.ordinal = def.ordinal;
                    if (def.width != null && def.width.getLeft() != null) {
                        if (def.integerFormat.mandatoryDigits < def.width.getLeft()) {
                            def.integerFormat.mandatoryDigits = def.width.getLeft();
                        }
                    }
                    if (def.component == 'Y') {
                        def.n = -1;
                        if (def.width != null && def.width.getRight() != null) {
                            def.n = def.width.getRight();
                            def.integerFormat.mandatoryDigits = def.n;
                        } else if (def.integerFormat.primary == formats.DECIMAL) {
                            int w = def.integerFormat.mandatoryDigits + def.integerFormat.optionalDigits;
                            if (w >= 2) {
                                def.n = w;
                            }
                        }
                    }
                }
                if (def.integerFormat != null && !format.parts.isEmpty()
                    && (def.integerFormat.primary == formats.DECIMAL || def.component == 'f')) {
                    // If this number directly follows another one, then the number of digits of the
                    // previous one must be fixed for parsing
                    Format previous = format.parts.lastElement().integerFormat;
                    if (previous != null) {
                        previous.parseWidth = previous.mandatoryDigits;
                    }
                }
                if (def.component == 'Z' || def.component == 'z') {
                    // an offset has no ordinal form, so the 'o' modifier is ignored
                    def.integerFormat = analyseIntegerPicture(def.presentation1);
                }
                format.parts.add(def);
                start = pos + 1;
            }
            pos++;
        }
        format.addLiteral(picture, start, pos);
        return format;
    }

    // The largest width modifier allowed, as in the jsonata-js reference
    private static final int MAX_WIDTH = 100;

    private static Integer parseWidth(String wm) {
        if (wm == null || wm.equals("*")) {
            return null;
        }
        // a large width would produce a long string from a small expression
        int width;
        try {
            width = Integer.parseInt(wm);
        } catch (NumberFormatException e) {
            if (wm.matches("\\+?\\p{Nd}+")) {
                throw new JException("D3142", -1, wm);
            }
            throw e;
        }
        if (width > MAX_WIDTH) {
            throw new JException("D3142", -1, wm);
        }
        return width;
    }

    private static String[] days = {
        "", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };
    private static String[] months = {
        "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"
    };

    private static PictureFormat iso8601Spec = null;

    public static String formatDateTime(long millis, String picture, String timezone) {
        int offsetHours = 0;
        int offsetMinutes = 0;

        if (timezone != null) {
            int offset = Integer.parseInt(timezone);
            offsetHours = offset / 100;
            offsetMinutes = offset % 100;
        }
        PictureFormat formatSpec;
        if (picture == null) {
            if (iso8601Spec == null) {
                iso8601Spec = analyseDateTimePicture("[Y0001]-[M01]-[D01]T[H01]:[m01]:[s01].[f001][Z01:01t]");
            }
            formatSpec = iso8601Spec;
        } else {
            formatSpec = analyseDateTimePicture(picture);
        }

        long offsetMillis = (60L * offsetHours + offsetMinutes) * 60 * 1000;
        // millis is checked first, so that adding the offset can't overflow
        if (!isValidMillis(millis) || !isValidMillis(millis + offsetMillis)) {
            return null;
        }
        LocalDateTime dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis + offsetMillis), ZoneOffset.UTC);
        String result = "";
        for (SpecPart part : formatSpec.parts) {
            if (part.type.equals("literal")) {
                result += part.value;
            } else {
                result += formatComponent(dateTime, part, offsetHours, offsetMinutes);
            }
        }

        return result;
    }

    private static String formatComponent(LocalDateTime date, SpecPart markerSpec, int offsetHours, int offsetMinutes) {
        String componentValue = getDateTimeFragment(date, markerSpec.component);

        if ("YMDdFWwXxHhms".indexOf(markerSpec.component) != -1) {
            if (markerSpec.component == 'Y') {
                if (markerSpec.n != -1) {
                    componentValue = "" + (int) (Integer.parseInt(componentValue) % Math.pow(10, markerSpec.n));
                }
            }
            if (markerSpec.names != null) {
                if (markerSpec.component == 'M' || markerSpec.component == 'x') {
                    componentValue = months[Integer.parseInt(componentValue) - 1];
                } else if (markerSpec.component == 'F') {
                    componentValue = days[Integer.parseInt(componentValue)];
                } else {
                    throw new JException("D3133", -1, markerSpec.component);
                }
                if (markerSpec.names == tcase.UPPER) {
                    componentValue = componentValue.toUpperCase(Locale.ROOT);
                } else if (markerSpec.names == tcase.LOWER) {
                    componentValue = componentValue.toLowerCase(Locale.ROOT);
                }
                if (markerSpec.width != null && markerSpec.width.getRight() != null && componentValue.length() > markerSpec.width.getRight()) {
                    componentValue = componentValue.substring(0, markerSpec.width.getRight());
                }
            } else {
                componentValue = formatInteger(Integer.parseInt(componentValue), markerSpec.integerFormat);
            }
        } else if (markerSpec.component == 'f') {
            int millis = Integer.parseInt(componentValue);
            componentValue = markerSpec.integerFormat.primary == formats.DECIMAL
                ? formatFractionalSeconds(millis, markerSpec)
                : formatInteger(millis, markerSpec.integerFormat);
        } else if (markerSpec.component == 'Z' || markerSpec.component == 'z') {
            int offset = offsetHours * 100 + offsetMinutes;
            // Format the magnitude and add the sign once, so that it is not repeated
            // on the minutes or lost when the hours are zero
            if (markerSpec.integerFormat.regular) {
                componentValue = formatInteger(Math.abs(offset), markerSpec.integerFormat);
            } else {
                int numDigits = markerSpec.integerFormat.mandatoryDigits;
                if (numDigits == 1 || numDigits == 2) {
                    componentValue = formatInteger(Math.abs(offsetHours), markerSpec.integerFormat);
                    if (offsetMinutes != 0) {
                        componentValue += ":" + formatInteger(Math.abs(offsetMinutes), "00");
                    }
                } else if (numDigits == 3 || numDigits == 4) {
                    componentValue = formatInteger(Math.abs(offset), markerSpec.integerFormat);
                } else {
                    throw new JException("D3134", -1);
                }
            }
            componentValue = (offset < 0 ? "-" : "+") + componentValue;
            if (markerSpec.component == 'z') {
                componentValue = "GMT" + componentValue;
            }
            if (offset == 0 && markerSpec.presentation2 != null && markerSpec.presentation2 == 't') {
                componentValue = "Z";
            }
        } else if (markerSpec.component == 'P') {
            // §9.8.4.7 Formatting Other Components
            // Formatting P for am/pm
            // getDateTimeFragment() always returns am/pm lower case so check for UPPER here
            if (markerSpec.names == tcase.UPPER) {
                componentValue = componentValue.toUpperCase(Locale.ROOT);
            }
        }
        return componentValue;
    }

    /**
     * The least and most digits of fractional seconds
     */
    private static Pair<Integer, Integer> fractionalSecondsDigits(SpecPart markerSpec) {
        // The empty modifier keeps any semicolon in the picture a grouping separator
        Format format = analyseIntegerPicture(markerSpec.presentation1 + ";");
        int minDigits = format.mandatoryDigits;
        int maxDigits = minDigits + format.optionalDigits;
        if (markerSpec.width != null) {
            if (markerSpec.width.getLeft() != null) {
                minDigits = Math.max(minDigits, markerSpec.width.getLeft());
            }
            maxDigits = Math.max(maxDigits, minDigits);
            if (markerSpec.width.getRight() != null) {
                maxDigits = Math.max(maxDigits, markerSpec.width.getRight());
            }
        } else if (markerSpec.presentation1.codePointCount(0, markerSpec.presentation1.length()) == 1) {
            maxDigits = 3; // a single digit allows the full millisecond precision
        }
        return new Pair<>(minDigits, maxDigits);
    }

    /**
     * Formats milliseconds as a decimal fraction of a second (XPath F&amp;O 9.8.4.5): digits
     * are padded and truncated on the right, so 29 ms is .029 with [f1] and .02 with [f01].
     */
    private static String formatFractionalSeconds(int millis, SpecPart markerSpec) {
        int[] picture = markerSpec.presentation1.codePoints().toArray();
        // The empty modifier keeps any semicolon in the picture a grouping separator
        Format format = analyseIntegerPicture(markerSpec.presentation1 + ";");
        Pair<Integer, Integer> digits = fractionalSecondsDigits(markerSpec);
        int minDigits = digits.getLeft();
        int maxDigits = digits.getRight();

        StringBuilder fraction = new StringBuilder(Functions.leftPad("" + millis, 3, "0"));
        while (fraction.length() > minDigits && fraction.charAt(fraction.length() - 1) == '0') {
            fraction.setLength(fraction.length() - 1);
        }
        while (fraction.length() < minDigits) {
            fraction.append('0');
        }
        if (fraction.length() > maxDigits) {
            fraction.setLength(maxDigits);
        }

        // Grouping separators are placed by counting digits from the left
        StringBuilder result = new StringBuilder();
        int digit = 0;
        for (int c : picture) {
            if (c == '#' || (c >= format.zeroCode && c <= format.zeroCode + 9)) {
                if (digit < fraction.length()) {
                    result.appendCodePoint(format.zeroCode + fraction.charAt(digit) - '0');
                }
                digit++;
            } else if (digit < fraction.length()) {
                result.appendCodePoint(c);
            }
        }
        for (; digit < fraction.length(); digit++) {
            result.appendCodePoint(format.zeroCode + fraction.charAt(digit) - '0');
        }
        return result.toString();
    }

    private static String getDateTimeFragment(LocalDateTime date, Character component) {
        String componentValue = "";
        switch (component) {
            case 'Y': // year
                componentValue = "" + date.getYear();
                break;
            case 'M': // month in year
                componentValue = "" + date.getMonthValue();
                break;
            case 'D': // day in month
                componentValue = "" + date.getDayOfMonth();
                break;
            case 'd': // day in year
                componentValue = "" + date.getDayOfYear();
                break;
            case 'F': // day of week
                componentValue = "" + date.getDayOfWeek().getValue();
                break;
            case 'W': // week in year
                componentValue = "" + date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
                break;
            case 'w': // week in month: a week belongs to the month of its Thursday
                componentValue = "" + ((date.with(DayOfWeek.THURSDAY).getDayOfMonth() - 1) / 7 + 1);
                break;
            case 'X': // ISO week-numbering year
                componentValue = "" + date.get(IsoFields.WEEK_BASED_YEAR);
                break;
            case 'x': // ISO week-numbering month
                componentValue = "" + date.with(DayOfWeek.THURSDAY).getMonthValue();
                break;
            case 'H': // hour in day (24 hours)
                componentValue = "" + date.getHour();
                break;
            case 'h': //hour in day (12 hours)
                int hour = date.getHour();
                if (hour > 12) {
                    hour -= 12;
                } else if (hour == 0) {
                    hour = 12;
                }
                componentValue = "" + hour;
                break;
            case 'P':
                componentValue = date.getHour() < 12 ? "am" : "pm";
                break;
            case 'm':
                componentValue = "" + date.getMinute();
                break;
            case 's':
                componentValue = "" + date.getSecond();
                break;
            case 'f':
                componentValue = "" + (date.getNano() / 1000000);
                break;
            case 'Z':
            case 'z':
                break;
            case 'C':
                componentValue = "ISO";
                break;
            case 'E':
                componentValue = "ISO";
                break;
        }
        return componentValue;
    }

    // The last date in JavaScript, in milliseconds since the epoch. The first is its negative.
    private static final long MAX_MILLIS = 8_640_000_000_000_000L;
    // The year of that date
    private static final int MAX_YEAR = 275_760;
    // The largest time zone, in minutes, that can be applied to a date without overflowing a long
    private static final long MAX_OFFSET = 150_000_000_000_000L;

    private static boolean isValidMillis(long millis) {
        return millis >= -MAX_MILLIS && millis <= MAX_MILLIS;
    }

    public static Long parseDateTime(String timestamp, String picture) {
        PictureFormat formatSpec = analyseDateTimePicture(picture);
        PictureMatcher matchSpec = generateMatcher(formatSpec);
        List<String> values = new TimestampMatcher(matchSpec.parts, timestamp).match();
        if (values != null) {
            int dmA = 161;
            int dmB = 130;
            int dmC = 84;
            int dmD = 72;
            int tmA = 23;
            int tmB = 47;

            Map<Character, Integer> components = new HashMap<>();
            Map<Character, Long> offsets = new HashMap<>(); // the time zones, in minutes
            for (int i = 0; i < values.size(); i++) {
                MatcherPart mpart = matchSpec.parts.get(i);
                try {
                    long value = mpart.parse(values.get(i));
                    if (mpart.prefix != null) {
                        offsets.put(mpart.component, value);
                    } else {
                        components.put(mpart.component, (int) value);
                    }
                } catch (UnsupportedOperationException e) {
                    // a literal, or an unknown name: the component is then present without a value
                    if (mpart.literal == null) {
                        components.put(mpart.component, null);
                    }
                }
            }

            if (components.isEmpty() && offsets.isEmpty()) {
                // nothing specified
                return null;
            }

            int mask = 0;

            for (char part : "YXMxWwdD".toCharArray()) {
                mask <<= 1;
                if (components.get(part) != null) {
                    mask += 1;
                }
            }
            boolean dateA = isType(dmA, mask);
            boolean dateB = !dateA && isType(dmB, mask);
            boolean dateC = isType(dmC, mask);
            boolean dateD = !dateC && isType(dmD, mask);

            mask = 0;
            // am without an hour doesn't specify anything
            boolean onlyAm = components.get('h') == null && Integer.valueOf(0).equals(components.get('P'));
            for (char part : "PHhmsf".toCharArray()) {
                mask <<= 1;
                if (components.get(part) != null && !(part == 'P' && onlyAm)) {
                    mask += 1;
                }
            }

            boolean timeA = isType(tmA, mask);
            boolean timeB = !timeA && isType(tmB, mask);

            String dateComps = dateB ? "Yd" : dateC ? "XxwF" : dateD ? "XWF" : "YMD";
            String timeComps = timeB ? "Phmsf" : "Hmsf";
            String comps = dateComps + timeComps;

            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

            boolean startSpecified = false;
            boolean endSpecified = false;
            for (char part : comps.toCharArray()) {
                if (components.get(part) == null) {
                    if (startSpecified) {
                        components.put(part, "MDd".indexOf(part) != -1 ? 1 : 0);
                        endSpecified = true;
                    } else {
                        // am/pm defaults to am, as in jsonata-js
                        components.put(part, part == 'P' ? 0 : Integer.parseInt(getDateTimeFragment(now, part)));
                    }
                } else {
                    startSpecified = true;
                    if (endSpecified) {
                        throw new JException("D3136", -1);
                    }
                }
            }
            if (components.get('M') != null && components.get('M') > 0) {
                components.put('M', components.get('M') - 1);
            } else {
                components.put('M', 0);
            }
            if (!dateC && !dateD && components.get('Y') > MAX_YEAR) {
                // LocalDateTime can't represent some of these years
                return null;
            }
            if (dateB) {
                LocalDateTime firstJan = LocalDateTime.of(components.get('Y'), Month.JANUARY, 1, 0, 0);
                firstJan = firstJan.withDayOfYear(components.get('d'));
                components.put('M', firstJan.getMonthValue() - 1);
                components.put('D', firstJan.getDayOfMonth());
            }
            if (dateC) {
                //TODO implement this
                //parsing this format not currently supported
                throw new JException("D3136", -1);
            }
            if (dateD) {
                //TODO implement this
                // parsing this format (ISO week date) not currently supported
                throw new JException("D3136", -1);
            }
            if (timeB) {
                components.put('H', components.get('h') == 12 ? 0 : components.get('h'));
                if (components.get('P') == 1) {
                    components.put('H', components.get('H') + 12);
                }
            }
            LocalDateTime cal = LocalDateTime.of(components.get('Y'), components.get('M') + 1, components.get('D'), components.get('H'), components.get('m'), components.get('s'),
                components.get('f') * 1000000);
            long millis = cal.toInstant(ZoneOffset.UTC).toEpochMilli();
            if (Math.abs(millis) > MAX_MILLIS) {
                return null;
            }
            Long offset = offsets.get('Z') != null ? offsets.get('Z') : offsets.get('z');
            if (offset == null) {
                return millis;
            }
            if (Math.abs(offset) > MAX_OFFSET) {
                return null;
            }
            return millis - offset * 60 * 1000;
        }
        return null;
    }

    private static boolean isType(int type, int mask) {
        return ((~type & mask) == 0) && (type & mask) != 0;
    }

    private static PictureMatcher generateMatcher(PictureFormat formatSpec) {
        PictureMatcher matcher = new PictureMatcher();
        for (final SpecPart part : formatSpec.parts) {
            MatcherPart res;
            if (part.type.equals("literal")) {
                res = new MatcherPart(null) {

                    public long parse(String value) {
                        throw new UnsupportedOperationException();
                    }
                };
                res.literal = canonicalize(part.value);
            } else if (part.component == 'Z' || part.component == 'z') {
                final boolean hasSeparator = part.integerFormat.groupingSeparators.size() == 1 && part.integerFormat.regular;
                // With the 't' modifier, a UTC offset of zero is written as "Z"
                final boolean utcMarker = part.presentation2 != null && part.presentation2 == 't';
                res = new MatcherPart(DIGITS) {

                    public long parse(String value) {
                        if (utcMarker && value.equalsIgnoreCase("Z")) {
                            return 0;
                        }
                        if (part.component == 'z') {
                            value = value.substring(3);
                        }
                        // The sign applies to the whole offset, including the minutes
                        // (and hours that parse to zero, e.g. -00:30)
                        final int sign = value.startsWith("-") ? -1 : 1;
                        value = value.substring(1);
                        long offsetHours = 0, offsetMinutes = 0;
                        if (hasSeparator) {
                            int hoursEnd = 0;
                            while (value.charAt(hoursEnd) >= '0' && value.charAt(hoursEnd) <= '9') {
                                hoursEnd++;
                            }
                            int separatorLength = part.integerFormat.groupingSeparators.get(0).character.length();
                            offsetHours = parseOffsetNumber(value.substring(0, hoursEnd));
                            offsetMinutes = parseOffsetNumber(value.substring(hoursEnd + separatorLength));
                        } else if (value.indexOf(':') != -1) {
                            offsetHours = parseOffsetNumber(value.substring(0, value.indexOf(':')));
                            offsetMinutes = parseOffsetNumber(value.substring(value.indexOf(':') + 1));
                        } else {
                            int numdigits = value.length();
                            if (numdigits <= 2) {
                                offsetHours = parseOffsetNumber(value);
                            } else {
                                // the last two digits are the minutes: 0530 or 530
                                offsetHours = parseOffsetNumber(value.substring(0, numdigits - 2));
                                offsetMinutes = parseOffsetNumber(value.substring(numdigits - 2));
                            }
                        }
                        return sign * (offsetHours * 60 + offsetMinutes);
                    }
                };
                res.prefix = part.component == 'z' ? "GMT" : "";
                res.utcMarker = utcMarker;
                // If directly followed by digits, the number of digits is fixed: the minutes after
                // a separator, or else the hours in [Z01], or the hours and minutes in [Z0001]
                int digits = part.integerFormat.mandatoryDigits;
                boolean fixed = part.integerFormat.parseWidth != 0;
                if (hasSeparator) {
                    GroupingSeparator grouping = part.integerFormat.groupingSeparators.get(0);
                    res.separator = canonicalize(grouping.character);
                    if (fixed) {
                        res.setWidth(grouping.position, grouping.position);
                    }
                } else {
                    // [Z0] and [Z01] write any minutes as two digits after a colon
                    res.minutes = digits <= 2;
                    if (fixed && (digits == 2 || digits == 4)) {
                        res.setWidth(digits, digits);
                    }
                }
            } else if (part.component == 'f') {
                res = new MatcherPart(DIGITS) {
                    public long parse(String value) {
                        // A decimal fraction: 5 is 500 ms. Digits after the third are ignored.
                        return Integer.parseInt((value + "00").substring(0, 3));
                    }
                };
                if (part.integerFormat != null && part.integerFormat.parseWidth != 0
                    && part.integerFormat.primary == formats.DECIMAL) {
                    Pair<Integer, Integer> digits = fractionalSecondsDigits(part);
                    if (digits.getLeft().equals(digits.getRight())) {
                        res.setWidth(digits.getLeft(), digits.getLeft());
                    }
                }
            } else if (part.integerFormat != null) {
                res = generateMatcher(part.component, part.integerFormat);
            } else {
                // The names are matched in any case, so [MN] and [Mn] read APRIL and april
                final Map<String, Integer> lookup = new HashMap<>();
                if (part.component == 'M' || part.component == 'x') {
                    for (int i = 0; i < months.length; i++) {
                        if (part.width != null && part.width.getRight() != null) {
                            lookup.put(abbreviate(months[i], part.width.getRight()).toLowerCase(Locale.ROOT), i + 1);
                        } else {
                            lookup.put(months[i].toLowerCase(Locale.ROOT), i + 1);
                        }
                    }
                } else if (part.component == 'F') {
                    for (int i = 1; i < days.length; i++) {
                        if (part.width != null && part.width.getRight() != null) {
                            lookup.put(abbreviate(days[i], part.width.getRight()).toLowerCase(Locale.ROOT), i);
                        } else {
                            lookup.put(days[i].toLowerCase(Locale.ROOT), i);
                        }
                    }
                } else if (part.component == 'P') {
                    lookup.put("am", 0);
                    lookup.put("pm", 1);
                } else {
                    throw new JException("D3133", -1, part.component);
                }
                res = new MatcherPart(LETTERS) {

                    public long parse(String value) {
                        Integer res = lookup.get(value.toLowerCase(Locale.ROOT));
                        if (res == null)
                            throw new UnsupportedOperationException("unknown name"); // ignored, i.e. undefined like in JS
                        return res;
                    }
                };
            }
            res.component = part.component;
            matcher.parts.add(res);
        }
        return matcher;
    }

    /**
     * The value without the grouping separators and any ordinal suffix of a decimal picture,
     * and with its digits in ASCII. Returns null if the picture is not decimal.
     */
    public static String toAsciiDigits(String value, String picture) {
        Format format = analyseIntegerPicture(picture);
        return format.primary == formats.DECIMAL ? toAsciiDigits(value, format) : null;
    }

    private static String toAsciiDigits(String value, Format format) {
        if (format.ordinal) {
            value = value.substring(0, Math.max(0, value.length() - 2)); // strip off the suffix
        }
        Set<String> separators = new HashSet<>();
        for (GroupingSeparator separator : format.groupingSeparators) {
            if (separators.add(separator.character)) {
                value = value.replace(separator.character, "");
            }
        }
        StringBuilder digits = new StringBuilder();
        value.codePoints().forEach(c -> digits.appendCodePoint(
            c >= format.zeroCode && c <= format.zeroCode + 9 ? c - format.zeroCode + '0' : c));
        return digits.toString();
    }

    private static String abbreviate(String name, int maxWidth) {
        return name.length() > maxWidth ? name.substring(0, maxWidth) : name;
    }

    /**
     * The hours or minutes of a time zone. Numbers too large to be used are limited to one that is above
     * MAX_OFFSET, but doesn't overflow when the hours are converted to minutes.
     */
    private static long parseOffsetNumber(String digits) {
        return (long) Math.min(Double.parseDouble(digits), 1e15);
    }

    private static MatcherPart generateMatcher(char component, Format formatSpec) {
        MatcherPart matcher;
        final boolean isUpper = formatSpec.case_type == tcase.UPPER;
        switch (formatSpec.primary) {
            case LETTERS: {
                matcher = new MatcherPart(LETTERS) {

                    public long parse(String value) {
                        return (int) lettersToDouble(value, isUpper ? 'A' : 'a');
                    }
                };
                break;
            }
            case ROMAN: {
                matcher = new MatcherPart(ROMAN_DIGITS) {

                    public long parse(String value) {
                        return romanToDecimal(isUpper ? value : value.toUpperCase(Locale.ROOT));
                    }
                };
                break;
            }
            case WORDS: {
                matcher = new MatcherPart(null) {

                    public long parse(String value) {
                        return wordsToNumber(value.toLowerCase(Locale.ROOT));
                    }
                };
                matcher.words = true;
                break;
            }
            case DECIMAL: {
                matcher = new MatcherPart(DIGITS) {

                    public long parse(String value) {
                        // a number too large for an int gives Integer.MAX_VALUE
                        return (int) Double.parseDouble(toAsciiDigits(value, formatSpec));
                    }
                };
                if (formatSpec.parseWidth >= 2) {
                    // not for a single digit, so that [Y][M][D] reads 20181123
                    matcher.setWidth(formatSpec.parseWidth, formatSpec.parseWidth);
                } else if (component == 'Y') {
                    matcher.setWidth(2, Math.max(4, formatSpec.mandatoryDigits));
                } else if ("MDHhms".indexOf(component) != -1) {
                    // [M001] is written with leading zeros
                    matcher.setWidth(1, Math.max(2, formatSpec.mandatoryDigits));
                }
                matcher.ordinal = formatSpec.ordinal;
                break;
            }
            case SEQUENCE:
            default: {
                throw new JException("D3130", -1, formatSpec.token);
            }
        }
        return matcher;
    }

    public static int lettersToDecimal(String letters, char aChar) {
        int decimal = 0;
        char[] chars = letters.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            decimal += (chars[chars.length - i - 1] - aChar + 1) * Math.pow(26, i);
        }
        return decimal;
    }

    /**
     * double version of above, for numbers of any size
     */
    public static double lettersToDouble(String letters, char aChar) {
        double decimal = 0;
        char[] chars = letters.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            decimal += (chars[chars.length - i - 1] - aChar + 1) * Math.pow(26, i);
        }
        return decimal;
    }

    private static class PictureMatcher {

        Vector<MatcherPart> parts = new Vector<>();
    }

    private static final String DIGITS = "0123456789";
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String ROMAN_DIGITS = "MDCLXVI";

    /**
     * Matches one part of a picture: a literal, a number in words, or a run of characters.
     * All text is in the form returned by canonicalize.
     */
    private static abstract class MatcherPart {

        Character component;
        String literal;            // the exact text, or null
        boolean words = false;     // a number in words
        final String chars;        // otherwise, the characters of the run
        int minWidth = 1;          // the least and most characters of the run
        int maxWidth = Integer.MAX_VALUE;
        boolean ordinal = false;   // the run is followed by th, st, nd or rd
        // Only for a time zone
        String prefix;             // the text before the sign, or null if this is not a time zone
        String separator;          // between the hours and the minutes, or null
        boolean minutes = false;   // the run can be followed by a colon and two digits
        boolean utcMarker = false; // "Z" also matches

        public abstract long parse(String value);

        MatcherPart(String chars) {
            this.chars = chars;
        }

        void setWidth(int min, int max) {
            minWidth = min;
            maxWidth = max;
        }
    }

    /**
     * Converts text to the form used to compare it in any case, like jsonata-js: each character in upper case,
     * unless that would make a non-ASCII character ASCII. The length doesn't change.
     */
    private static String canonicalize(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char upper = Character.toUpperCase(chars[i]);
            if (chars[i] < 128 || upper >= 128) {
                chars[i] = upper;
            }
        }
        return new String(chars);
    }

    // The words that a number can be made of, in the order that they are tried: the longest words first,
    // so that "fourth" is not read as "four", whatever follows it
    private static final List<String> NUMBER_WORDS = createNumberWords();

    private static List<String> createNumberWords() {
        List<String> words = new ArrayList<>(wordValues.keySet());
        words.add("and");
        words.sort(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));
        words.addAll(List.of("-", ",", " "));
        return words.stream().map(DateTimeUtils::canonicalize).collect(Collectors.toList());
    }

    /**
     * Finds the text matching each part of a picture. It finds the same match as a regex made by concatenating
     * the parts: each part takes as much as it can, then less until the rest of the timestamp matches.
     * A regex can take a very long time to find that a timestamp doesn't match. This records what has failed, so
     * that the time taken is proportional to the length of the timestamp times the number of parts.
     */
    private static class TimestampMatcher {

        // The largest length times number of parts, as in the jsonata-js reference
        private static final int MAX_MATCH_SIZE = 1_000_000;

        private final List<MatcherPart> parts;
        private final String timestamp;
        private final String text;
        private final int length;
        private final Map<String, int[]> runEnds = new HashMap<>();
        private final Map<String, boolean[]> occurrences = new HashMap<>();

        TimestampMatcher(List<MatcherPart> parts, String timestamp) {
            this.parts = parts;
            this.timestamp = timestamp;
            this.text = canonicalize(timestamp);
            this.length = text.length();
        }

        /**
         * Returns the text of each part, or null if the timestamp doesn't match
         */
        List<String> match() {
            int count = parts.size();
            // Each part matches at least one character
            if (count == 0 || count > length || (long) count * (length + 1) > MAX_MATCH_SIZE) {
                return null;
            }
            List<Cursor> cursors = new ArrayList<>();
            for (MatcherPart part : parts) {
                cursors.add(new Cursor(part));
            }
            int index = 0;
            cursors.get(0).start(0);
            while (index >= 0) {
                Cursor cursor = cursors.get(index);
                int end = cursor.next();
                if (end == -1) {
                    cursor.failed[cursor.start] = true;
                    index--;
                } else if (index == count - 1) {
                    if (end == length) {
                        List<String> values = new ArrayList<>();
                        for (int i = 0; i < count; i++) {
                            int to = i == count - 1 ? length : cursors.get(i + 1).start;
                            values.add(timestamp.substring(cursors.get(i).start, to));
                        }
                        return values;
                    }
                } else if (!cursors.get(index + 1).failed[end]) {
                    index++;
                    cursors.get(index).start(end);
                }
            }
            return null;
        }

        /**
         * Steps through the positions where a part can end, in the order that a regex would try them
         */
        private class Cursor {

            private final MatcherPart part;
            private final int[] ends;             // for each position, where the run of characters there ends
            private final boolean[] literals;     // the positions where the literal occurs
            private final boolean[] visited;      // the positions reached by a number in words
            private final int[] untried;          // links to the closest position before that has not been tried
            final boolean[] failed = new boolean[length + 1]; // the start positions that can't match
            int start;
            private final ArrayList<Integer> first = new ArrayList<>(); // the ends to try first, in reverse
            private int low, high;                // then the ends from high down to low

            Cursor(MatcherPart part) {
                this.part = part;
                literals = part.literal == null ? null
                    : occurrences.computeIfAbsent(part.literal, TimestampMatcher.this::findOccurrences);
                visited = part.words ? new boolean[length + 1] : null;
                ends = part.chars == null ? null : runEnds.computeIfAbsent(part.chars, TimestampMatcher.this::findRunEnds);
                untried = part.chars == null || part.ordinal || part.minWidth == part.maxWidth ? null : new int[length + 1];
                if (untried != null) {
                    for (int i = 0; i <= length; i++) {
                        untried[i] = i;
                    }
                }
            }

            void start(int pos) {
                start = pos;
                first.clear();
                low = 1;
                high = 0;
                if (part.literal != null) {
                    if (literals[pos]) {
                        first.add(pos + part.literal.length());
                    }
                } else if (part.words) {
                    findWords();
                } else {
                    findRun(pos);
                }
            }

            int next() {
                if (!first.isEmpty()) {
                    return first.remove(first.size() - 1);
                }
                if (high < low) {
                    return -1;
                }
                // Going back to this part means that this end has failed, so it's not tried again
                int end = high;
                untried[end] = end - 1;
                high = findUntried(end);
                return end;
            }

            private int findUntried(int pos) {
                while (untried[pos] != pos) {
                    untried[pos] = untried[untried[pos]];
                    pos = untried[pos];
                }
                return pos;
            }

            private void findRun(int from) {
                if (part.prefix != null) {
                    if (part.utcMarker && text.startsWith("Z", from)) {
                        first.add(from + 1);
                        return;
                    }
                    if (!text.startsWith(part.prefix, from)) {
                        return;
                    }
                    from += part.prefix.length();
                    if (!text.startsWith("-", from) && !text.startsWith("+", from)) {
                        return;
                    }
                    from++;
                    if (part.separator != null) {
                        int hoursEnd = ends[from];
                        if (hoursEnd == from || !text.startsWith(part.separator, hoursEnd)) {
                            return;
                        }
                        from = hoursEnd + part.separator.length();
                    }
                }
                int width = ends[from] - from;
                if (width < part.minWidth) {
                    return;
                }
                if (part.ordinal) {
                    int end = from + width;
                    if (width <= part.maxWidth && end + 2 <= length
                        && List.of("TH", "ST", "ND", "RD").contains(text.substring(end, end + 2))) {
                        first.add(end + 2);
                    }
                    return;
                }
                int end = from + Math.min(width, part.maxWidth);
                if (part.minWidth == part.maxWidth) {
                    first.add(end);
                } else {
                    low = from + part.minWidth;
                    high = findUntried(end);
                }
                if (part.minutes && text.startsWith(":", end) && ends[end + 1] >= end + 3) {
                    // The minutes are tried before the hours on their own
                    first.add(end + 3);
                }
            }

            /**
             * Finds where a number in words can end. Each position is only continued from once, as the ends
             * found from there have already failed after that.
             */
            private void findWords() {
                if (visited[start]) {
                    return;
                }
                ArrayList<int[]> path = new ArrayList<>(); // positions, and the next word to try there
                path.add(new int[] {start, 0});
                while (!path.isEmpty()) {
                    int[] top = path.get(path.size() - 1);
                    if (top[1] == NUMBER_WORDS.size()) {
                        path.remove(path.size() - 1);
                        if (!path.isEmpty()) {
                            first.add(top[0]);
                        }
                        continue;
                    }
                    String word = NUMBER_WORDS.get(top[1]++);
                    int end = top[0] + word.length();
                    if (text.startsWith(word, top[0]) && !visited[end]) {
                        visited[end] = true;
                        path.add(new int[] {end, 0});
                    }
                }
                Collections.reverse(first);
            }
        }

        private int[] findRunEnds(String chars) {
            int[] ends = new int[length + 1];
            ends[length] = length;
            for (int i = length - 1; i >= 0; i--) {
                ends[i] = chars.indexOf(text.charAt(i)) == -1 ? i : ends[i + 1];
            }
            return ends;
        }

        /**
         * Finds the positions where the literal occurs in a single pass (Knuth-Morris-Pratt)
         */
        private boolean[] findOccurrences(String literal) {
            boolean[] found = new boolean[length + 1];
            if (literal.length() > length) {
                return found;
            }
            // For each prefix of the literal, the length of its longest proper prefix that is also a suffix of it
            int[] overlap = new int[literal.length()];
            for (int i = 1, matched = 0; i < literal.length(); i++) {
                while (matched > 0 && literal.charAt(i) != literal.charAt(matched)) {
                    matched = overlap[matched - 1];
                }
                if (literal.charAt(i) == literal.charAt(matched)) {
                    matched++;
                }
                overlap[i] = matched;
            }
            for (int i = 0, matched = 0; i < length; i++) {
                while (matched > 0 && text.charAt(i) != literal.charAt(matched)) {
                    matched = overlap[matched - 1];
                }
                if (text.charAt(i) == literal.charAt(matched)) {
                    matched++;
                }
                if (matched == literal.length()) {
                    found[i + 1 - matched] = true;
                    matched = overlap[matched - 1];
                }
            }
            return found;
        }
    }

}
