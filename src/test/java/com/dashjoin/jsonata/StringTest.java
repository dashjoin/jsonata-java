package com.dashjoin.jsonata;

import static com.dashjoin.jsonata.Jsonata.jsonata;
import java.util.Arrays;
import java.util.Map;
import java.util.regex.PatternSyntaxException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * see https://docs.jsonata.org/string-functions#string
 */
public class StringTest {

  @Test
  public void stringTest() {
    Assertions.assertEquals("abc", jsonata("$string($)").evaluate("abc"));
    Assertions.assertEquals("100", jsonata("$string(100.0)").evaluate(null));
  }

  @Test
  public void stringExponentTest() {
    Assertions.assertEquals("100", jsonata("$string(x)").evaluate(Map.of("x", 100.0)));
    Assertions.assertEquals("1000000000000000000", jsonata("$string(x)").evaluate(Map.of("x", 1000000000000000000.0)));
    // Assertions.assertEquals("100000000000000000000", jsonata("$string(x)").evaluate(Map.of("x", 100000000000000000000.0)));
    Assertions.assertEquals("1e+21", jsonata("$string(x)").evaluate(Map.of("x", 1000000000000000000000.0)));
  }

  @Test
  public void booleanTest() {
    Assertions.assertEquals("true", jsonata("$string($)").evaluate(true));
  }

  @Test
  public void numberTest() {
    Assertions.assertEquals("5", jsonata("$string(5)").evaluate(null));
  }

  @Test
  public void arrayTest() {
    Assertions.assertEquals(Arrays.asList("1", "2", "3", "4", "5"),
        jsonata("[1..5].$string()").evaluate(null));
  }

  @Test
  public void mapTest() {
    Assertions.assertEquals("{}", jsonata("$string($)").evaluate(Map.of()));
  }

  @Test
  public void map2Test() {
    Assertions.assertEquals("{\"x\":1}", jsonata("$string($)").evaluate(Map.of("x", 1)));
  }

  @Test
  public void escapeTest() {
    Assertions.assertEquals("{\"a\":\"\\\"\"}",
        jsonata("$string($)").evaluate(Map.of("a", "" + '"')));
    Assertions.assertEquals("{\"a\":\"\\\\\"}",
        jsonata("$string($)").evaluate(Map.of("a", "" + '\\')));
    Assertions.assertEquals("{\"a\":\"\\t\"}",
        jsonata("$string($)").evaluate(Map.of("a", "" + '\t')));
    Assertions.assertEquals("{\"a\":\"\\n\"}",
        jsonata("$string($)").evaluate(Map.of("a", "" + '\n')));
    Assertions.assertEquals("{\"a\":\"</\"}",
        jsonata("$string($)").evaluate(Map.of("a", "</")));
  }

  /**
   * Additional $split tests
   */
  @Test
  public void splitTest() {
    Object res;

    // Splitting on an undefined value
    res = jsonata("$split(a, '-')").evaluate(Map.of());
    Assertions.assertNull(res);

    // Splitting on an undefined value, equivalent to above
    res = jsonata("a ~> $split('-')").evaluate(Map.of());
    Assertions.assertNull(res);

    // Splitting empty string with empty separator must return empty list
    res = jsonata("$split('', '')").evaluate(null);
    Assertions.assertEquals(Arrays.asList(), res);

    // Split characters with limit
    res = jsonata("$split('a1b2c3d4', '', 4)").evaluate(null);
    Assertions.assertEquals(Arrays.asList("a", "1", "b", "2"), res);

    // Check string is not treated as regexp
    res = jsonata("$split('this..is.a.test', '.')").evaluate(null);
    //System.out.println( Functions.string(res, false));
    Assertions.assertEquals(Arrays.asList("this","","is","a","test"), res);
    
    // Check trailing empty strings
    res = jsonata("$split('this..is.a.test...', '.')").evaluate(null);
    //System.out.println( Functions.string(res, false));
    Assertions.assertEquals(Arrays.asList("this","","is","a","test","","",""), res);
  
    // Check trailing empty strings
    res = jsonata("$split('this..is.a.test...', /\\./)").evaluate(null);
    Assertions.assertEquals(Arrays.asList("this","","is","a","test","","",""), res);

    // Check string is not treated as regexp, trailing empty strings, and limit
    res = jsonata("$split('this.*.*is.*a.*test.*.*.*.*.*.*', '.*', 8)").evaluate(null);
    Assertions.assertEquals(Arrays.asList("this","","is","a","test","","",""), res);

    // Escaped regexp, trailing empty strings, and limit
    res = jsonata("$split('this.*.*is.*a.*test.*.*.*.*.*.*', /\\.\\*/, 8)").evaluate(null);
    Assertions.assertEquals(Arrays.asList("this","","is","a","test","","",""), res);
  }

  @Test
  public void trimTest() {
    Assertions.assertEquals("", jsonata("$trim(\"\n\")").evaluate(null));
    Assertions.assertEquals("", jsonata("$trim(\" \")").evaluate(null));
    Assertions.assertEquals("", jsonata("$trim(\"\")").evaluate(null));
    Assertions.assertEquals(null, jsonata("$trim(notthere)").evaluate(null));
  }
  
  @Test
  public void evalTest() {
    Assertions.assertEquals("AAA", jsonata("(\n"
        + "  $data := {'Wert1': 'AAA', 'Wert2': 'BBB'};\n"
        + "  $eval('$data.Wert1')\n"
        + ")").evaluate(null));
  }

  @Test
  public void regexTest() {
    // check for IndexOutOfBoundsException
    jsonata("/endsWithSlash-i/i");
  }

  /**
   * https://github.com/dashjoin/jsonata-java/issues/55
   * regexes use Java syntax, so a literal { must be escaped
   */
  @Test
  public void replaceTest() {
    Assertions.assertThrows(PatternSyntaxException.class,
        () -> jsonata("$replace($, /{par}/, '')").evaluate("http://example.org/test{par}"));
    Assertions.assertEquals("http://example.org/test",
        jsonata("$replace($, /\\{par\\}/, '')").evaluate("http://example.org/test{par}"));
  }

  /**
   * https://github.com/dashjoin/jsonata-java/issues/123
   * non-BMP characters (surrogate pairs) must be counted as one code point
   */
  @Test
  public void substringNonBmpTest() {
    // length omitted or larger than the remaining code points
    Assertions.assertEquals("bc", jsonata("$substring('😀bc', 1)").evaluate(null));
    Assertions.assertEquals("bc", jsonata("$substring('𝒳bc', 1)").evaluate(null));
    Assertions.assertEquals("😀bc", jsonata("$substring('😀bc', 0, 10)").evaluate(null));
    Assertions.assertEquals("bc", jsonata("$substring('😀bc', -2)").evaluate(null));
    Assertions.assertEquals("😀", jsonata("$substring('a😀😀', -1)").evaluate(null));

    // length must be counted from start, not from the beginning of the string
    Assertions.assertEquals("bc", jsonata("$substring('😀bc', 1, 2)").evaluate(null));
    Assertions.assertEquals("a", jsonata("$substring('😀abc', 1, 1)").evaluate(null));
    Assertions.assertEquals("b😀", jsonata("$substring('ab😀', 1, 2)").evaluate(null));
    Assertions.assertEquals("b", jsonata("$substring('😀bc', -2, 1)").evaluate(null));
    Assertions.assertEquals("😀", jsonata("$substring('😀😀😀x', 2, 1)").evaluate(null));

    // $pad uses substr internally
    Assertions.assertEquals("a😀😀😀😀", jsonata("$pad('a', 5, '😀')").evaluate(null));
    Assertions.assertEquals("😀😀😀😀a", jsonata("$pad('a', -5, '😀')").evaluate(null));
    Assertions.assertEquals("a😀x😀", jsonata("$pad('a', 4, '😀x')").evaluate(null));
    Assertions.assertEquals("😀---", jsonata("$pad('😀', 4, '-')").evaluate(null));
  }

  @Test
  public void substringLargeIndicesTest() {
    Assertions.assertEquals("ello", jsonata("$substring('hello', 1, 3000000000)").evaluate(null));
    Assertions.assertEquals("", jsonata("$substring('hello', 4294967297)").evaluate(null));
    Assertions.assertEquals("he", jsonata("$substring('hello', -4294967295, 2)").evaluate(null));
    Assertions.assertEquals("", jsonata("$substring('hello', 1, -4294967294)").evaluate(null));
  }

  /**
   * $encodeUrl works like encodeURI of JavaScript
   */
  @Test
  public void encodeUrlTest() {
    Jsonata expr = jsonata("$encodeUrl($)");
    // without a query
    Assertions.assertEquals("https://example.com/my%20report.pdf", expr.evaluate("https://example.com/my report.pdf"));
    Assertions.assertEquals("/api/items/a%20b", expr.evaluate("/api/items/a b"));
    // path, query and fragment
    Assertions.assertEquals("https://example.com/search?q=hello%20world", expr.evaluate("https://example.com/search?q=hello world"));
    Assertions.assertEquals("https://example.com/a%20b?q=1#part%202", expr.evaluate("https://example.com/a b?q=1#part 2"));
    Assertions.assertEquals("https://example.com/items?$filter=name%20eq%20'x'", expr.evaluate("https://example.com/items?$filter=name eq 'x'"));
    // the query is also a part of the host name
    Assertions.assertEquals("https://example.com/?e", expr.evaluate("https://example.com/?e"));
    // these characters stay as they are, all others are encoded
    String same = "AZaz09;,/?:@&=+$-_.!~*'()#";
    Assertions.assertEquals(same, expr.evaluate(same));
    Assertions.assertEquals("%20%22%25%3C%3E%5B%5C%5D%5E%60%7B%7C%7D%C3%A9%F0%9F%98%80", expr.evaluate(" \"%<>[\\]^`{|}é😀"));
  }

  /**
   * $decodeUrl works like decodeURI of JavaScript
   */
  @Test
  public void decodeUrlTest() {
    Jsonata expr = jsonata("$decodeUrl($)");
    Assertions.assertEquals("https://example.com/a b?q=é", expr.evaluate("https://example.com/a%20b?q=%C3%A9"));
    // a plus sign is no space
    Assertions.assertEquals("https://example.com/?q=a+b", expr.evaluate("https://example.com/?q=a+b"));
    // reserved characters stay encoded
    Assertions.assertEquals("https://example.com/?q=a%26b c%3dd", expr.evaluate("https://example.com/?q=a%26b%20c%3dd"));
    String same = "%3B%2C%2F%3F%3A%40%26%3D%2B%24%23";
    Assertions.assertEquals(same, expr.evaluate(same));
    Assertions.assertEquals("100% '%2F", expr.evaluate("100%25%20%27%252F"));
  }

  @Test
  public void decodeUrlComponentTest() {
    Jsonata expr = jsonata("$decodeUrlComponent($)");
    Assertions.assertEquals("a+b", expr.evaluate("a+b"));
    Assertions.assertEquals("a+b c&d", expr.evaluate("a%2Bb%20c%26d"));
    Assertions.assertEquals("1 + 1 = 2", jsonata("$decodeUrlComponent($encodeUrlComponent($))").evaluate("1 + 1 = 2"));
    Assertions.assertEquals("%2F/€", expr.evaluate("%252F%2f%E2%82%AC"));
  }

  /**
   * Malformed input throws D3140 like jsonata-js
   */
  @Test
  public void malformedUrlTest() {
    for (String fn : new String[] {"$decodeUrl", "$decodeUrlComponent"})
      for (String s : new String[] {"%zz", "%", "a%2", "%C3", "%C3%2F", "%E0%A4%A", "%FF", "%C0%AF", "%ED%A0%80", "%%26", "%\u0663\u0663"}) {
        JException ex = Assertions.assertThrows(JException.class, () -> jsonata(fn + "($)").evaluate(s), fn + " " + s);
        Assertions.assertEquals("D3140", ex.getError(), fn + " " + s);
      }
    for (String fn : new String[] {"$encodeUrl", "$encodeUrlComponent"})
      for (String s : new String[] {"\uDC00", "a\uDC00b", "\uD83D", "\uD83Da", "\uDE00\uD83D"}) {
        JException ex = Assertions.assertThrows(JException.class, () -> jsonata(fn + "($)").evaluate(s), fn);
        Assertions.assertEquals("D3140", ex.getError(), fn);
      }
    // a valid surrogate pair is fine
    Assertions.assertEquals("%F0%9F%98%80", jsonata("$encodeUrl($)").evaluate("😀"));
  }

  @Test
  public void testFieldnameWithSpecialChar() {
    Jsonata expr = jsonata("$ ~> |$|{}|");
    Object o = Map.of("a\nb", "c\nd");
    Assertions.assertEquals(o, expr.evaluate(o));
  }

  /**
   * With a limit, a string pattern is literal text, just like without one
   */
  @Test
  public void replaceLimitLiteralTest() {
    Assertions.assertEquals("axa", jsonata("$replace('a.a', '.', 'x', 1)").evaluate(null));
    Assertions.assertEquals("axb", jsonata("$replace('a(b', '(', 'x', 1)").evaluate(null));
    Assertions.assertEquals("a$0c", jsonata("$replace('abc', 'b', '$0', 1)").evaluate(null));
    Assertions.assertEquals("a$1c", jsonata("$replace('abc', 'b', '$1', 1)").evaluate(null));
  }

  /**
   * Inserted text must not be replaced again
   */
  @Test
  public void replaceLimitSinglePassTest() {
    for (String pattern : new String[] {"'a'", "/a/"}) {
      Assertions.assertEquals("aba", jsonata("$replace('aba', " + pattern + ", 'ba', 0)").evaluate(null));
      Assertions.assertEquals("baba", jsonata("$replace('aba', " + pattern + ", 'ba', 1)").evaluate(null));
      Assertions.assertEquals("babba", jsonata("$replace('aba', " + pattern + ", 'ba', 2)").evaluate(null));
      Assertions.assertEquals("babba", jsonata("$replace('aba', " + pattern + ", 'ba', 9)").evaluate(null));
      Assertions.assertEquals("babba", jsonata("$replace('aba', " + pattern + ", 'ba')").evaluate(null));
    }
    // anchors refer to the original string
    Assertions.assertEquals("aa", jsonata("$replace('aaa', /^a/, '', 2)").evaluate(null));
  }

  @Test
  public void replaceLimitGroupsTest() {
    Assertions.assertEquals("[a][b]c", jsonata("$replace('abc', /(\\w)/, '[$1]', 2)").evaluate(null));
    // a group that does not exist is replaced by an empty string
    Assertions.assertEquals("[][]c", jsonata("$replace('abc', /\\w/, '[$1]', 2)").evaluate(null));
  }

  @Test
  public void replaceLimitFunctionTest() {
    Assertions.assertEquals("zb", jsonata("$replace('ab', /a/, function($m){'z'}, 1)").evaluate(null));
    Assertions.assertEquals("<a><b>c", jsonata("$replace('abc', /(\\w)/, function($m){'<' & $m.groups[0] & '>'}, 2)").evaluate(null));
  }

  @Test
  public void replaceNegativeLimitTest() {
    JException ex = Assertions.assertThrows(JException.class, () -> jsonata("$replace('ababab', /ab/, 'x', -1)").evaluate(null));
    Assertions.assertEquals("D3011", ex.getError());
  }

  /**
   * In the replacement of a regex, only $ followed by a digit and $$ are special
   */
  @Test
  public void replaceDollarTest() {
    String[][] tests = {
      // replacement, expected
      {"$$", "a$c"}, {"x$$", "ax$c"}, {"$$x", "a$xc"}, {"$$$$", "a$$c"}, {"$$$", "a$$c"},
      {"$", "a$c"}, {"x$", "ax$c"}, {"$a$b", "a$a$bc"}, {"$^", "a$^c"}, {"$<", "a$<c"}, {"$<x>", "a$<x>c"},
      {"$1", "abc"}, {"$1$$", "ab$c"}, {"$$1", "a$1c"}, {"$$$1", "a$bc"}, {"$0$1$2", "abbc"}, {"$12", "ab2c"},
      {"$$5 $5", "a$5 c"},
      {"\\", "a\\c"}, {"x\\y", "ax\\yc"}, {"\\$", "a\\$c"}, {"\\$1", "a\\bc"},
    };
    for (String[] t : tests) {
      Assertions.assertEquals(t[1], jsonata("$replace('abc', /(b)/, $)").evaluate(t[0]), t[0]);
      Assertions.assertEquals(t[1], jsonata("$replace('abc', /(b)/, $, 1)").evaluate(t[0]), t[0]);
    }
  }

  /**
   * The result of a replacement function is literal text
   */
  @Test
  public void replaceFunctionDollarTest() {
    for (String s : new String[] {"$", "$$", "$0", "$1", "$x", "\\", "\\$"})
      Assertions.assertEquals("a" + s + "c", jsonata("($r := $; $replace('abc', /(b)/, function($m){$r}))").evaluate(s), s);
  }

    @Test
    public void padLongPadding() {
        String chars = "ab".repeat(50_000);
        Map<String, Object> input = Map.of("c", chars);
        Assertions.assertEquals(chars, jsonata("$pad('', 100000, c)").evaluate(input));
        Assertions.assertEquals(chars, jsonata("$pad('', -100000, c)").evaluate(input));
        Assertions.assertEquals("xabab", jsonata("$pad('x', 5, c)").evaluate(input));
        Assertions.assertEquals("xabcab", jsonata("$pad('x', 6, 'abc')").evaluate(null));
        Assertions.assertEquals("abcabcx", jsonata("$pad('x', -7, 'abc')").evaluate(null));
        Assertions.assertEquals("x  ", jsonata("$pad('x', 3, '')").evaluate(null));
        Assertions.assertEquals("x\ud83d\ude02b\ud83d\ude02", jsonata("$pad('x', 4, '\ud83d\ude02b')").evaluate(null));
    }

    @Test
    public void padSplitSurrogatePairs() {
        // the end of each copy of the padding and the start of the next form one character
        Map<String, Object> input = Map.of("c", "\ude02\ud83d");
        String padding = "\ude02" + "\ud83d\ude02".repeat(5);
        Assertions.assertEquals("x" + padding, jsonata("$pad('x', 7, c)").evaluate(input));
        Assertions.assertEquals(padding + "x", jsonata("$pad('x', -7, c)").evaluate(input));
    }
}
