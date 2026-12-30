package com.dashjoin.jsonata;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class DateTimeTest {
  @Test
  public void testFormatInteger() {
    Jsonata expr = Jsonata.jsonata("$toMillis('2018th', '[Y0001;o]')");
    Assertions.assertEquals(1514764800000L, expr.evaluate(null));
  }
  
  @Test
  public void testToMillis() {
    String noZoneTooPrecise = "2024-08-27T22:43:15.78133";
    Jsonata expr = Jsonata.jsonata("$fromMillis($toMillis($))");
    String timestamp = (String) expr.evaluate(noZoneTooPrecise);
    Assertions.assertTrue(timestamp.startsWith("2024-08-2"));
    Assertions.assertTrue(timestamp.endsWith(":43:15.781Z"));
  }

  // 2020-09-09T00:00:00Z
  private static final long BASE = 1599609600000L;

  private static Object toMillis(String timestamp, String picture) {
    return Jsonata.jsonata("$toMillis('" + timestamp + "', '" + picture + "')").evaluate(null);
  }

  @Test
  public void testToMillisNegativeOffsetAppliesSignToMinutes() {
    String pic = "[Y0001]-[M01]-[D01] [H01]:[m01]:[s01] [Z]";
    Assertions.assertEquals(BASE + 12600000L, toMillis("2020-09-09 00:00:00 -03:30", pic));
    Assertions.assertEquals(BASE + 1800000L, toMillis("2020-09-09 00:00:00 -00:30", pic));
    Assertions.assertEquals(BASE - 19800000L, toMillis("2020-09-09 00:00:00 +05:30", pic));
  }

  @Test
  public void testToMillisGmtAndCompactNegativeOffsets() {
    Assertions.assertEquals(BASE + 12600000L,
        toMillis("2020-09-09 00:00:00 GMT-03:30", "[Y0001]-[M01]-[D01] [H01]:[m01]:[s01] [z]"));
    Assertions.assertEquals(BASE + 12600000L,
        toMillis("2020-09-09 00:00:00 -0330", "[Y0001]-[M01]-[D01] [H01]:[m01]:[s01] [Z0001]"));
    Assertions.assertEquals(BASE + 18000000L,
        toMillis("2020-09-09 00:00:00 GMT-5", "[Y0001]-[M01]-[D01] [H01]:[m01]:[s01] [z01]"));
  }

  @Test
  public void testToMillisReadsUtcMarkerWithTModifier() {
    String pic = "[Y0001]-[M01]-[D01]T[H01]:[m01]:[s01].[f001][Z01:01t]";
    Assertions.assertEquals(1531310400000L, toMillis("2018-07-11T12:00:00.000Z", pic));
    Assertions.assertEquals(1531310400000L - 7200000L, toMillis("2018-07-11T12:00:00.000+02:00", pic));
    Assertions.assertEquals(1531310400000L + 12600000L, toMillis("2018-07-11T12:00:00.000-03:30", pic));
    // round trip with $fromMillis
    Jsonata expr = Jsonata.jsonata("$toMillis($fromMillis(1531310400000, '" + pic + "'), '" + pic + "')");
    Assertions.assertEquals(1531310400000L, expr.evaluate(null));
  }

  @Test
  public void testToMillisReadsUtcMarkerForGmtComponent() {
    String pic = "[Y0001]-[M01]-[D01]T[H01]:[m01]:[s01][z01:01t]";
    Jsonata expr = Jsonata.jsonata("$toMillis($fromMillis(1531310400000, '" + pic + "'), '" + pic + "')");
    Assertions.assertEquals(1531310400000L, expr.evaluate(null));
    Assertions.assertEquals(1531310400000L + 12600000L, toMillis("2018-07-11T12:00:00GMT-03:30", pic));
    Assertions.assertNull(toMillis("2018-07-11T12:00:00GMTZ", pic));
    // without the 't' modifier, Z is not accepted
    Assertions.assertNull(toMillis("2018-07-11T12:00:00Z", pic.replace("t]", "]")));
  }

  @Test
  public void testShortTimezonePictures() {
    String[][] cases = {
        {"[Z01]", "+0500", "+05"}, {"[Z01]", "-0330", "-03:30"}, {"[Z01]", "-0030", "-00:30"},
        {"[Z0]", "-0030", "-0:30"}, {"[Z0]", "-0500", "-5"}, {"[z01]", "-0330", "GMT-03:30"},
        {"[Z001]", "+0530", "+530"}, {"[Z001]", "-0330", "-330"}, {"[Z0001]", "-0030", "-0030"},
        {"[Z01:01]", "-0030", "-00:30"}, {"[Z01t]", "0000", "Z"}};
    for (String[] c : cases) {
      String label = c[0] + " " + c[1];
      Assertions.assertEquals(c[2],
          Jsonata.jsonata("$fromMillis(0, '" + c[0] + "', '" + c[1] + "')").evaluate(null), label);
      // and $toMillis reads it back
      String pic = "[Y0001]-[M01]-[D01]T[H01]:[m01]:[s01]" + c[0];
      Assertions.assertEquals(1531310400000L, Jsonata.jsonata(
          "$toMillis($fromMillis(1531310400000, '" + pic + "', '" + c[1] + "'), '" + pic + "')").evaluate(null), label);
    }
  }

  @Test
  public void testToMillisRejectsTrailingLineBreak() {
    for (String marker : new String[] {"[Z]", "[Z01:01t]", "[Z01]", "[Z0]"}) {
      String pic = "[Y0001]-[M01]-[D01]T[H01]:[m01]:[s01]" + marker;
      Assertions.assertEquals(1599618600000L, toMillis("2020-09-09T08:00:00+05:30", pic), marker);
      Assertions.assertNull(toMillis("2020-09-09T08:00:00+05:30\\n", pic), marker);
    }
  }

  @Test
  public void testFromMillisFractionalSeconds() {
    Object[][] cases = {
        {29, "[f1]", "029"}, {29, "[f]", "029"}, {29, "[f01]", "02"}, {29, "[f001]", "029"},
        {500, "[f1]", "5"}, {0, "[f1]", "0"}, {500, "[f01]", "50"}, {999, "[f01]", "99"},
        {50, "[f1,1-1]", "0"}, {33, "[f1,4]", "0330"}, {5, "[f1,1-3]", "005"}, {500, "[f01,*-3]", "50"},
        {33, "[f0#]", "03"}, {500, "[f0#]", "5"}, {33, "[f000001]", "033000"}, {-1, "[s].[f01]", "59.99"},
        {33, "[f0'00]", "0'33"}, {33, "[f0'0]", "0'3"}, {500, "[f0'#:#]", "5"},
        {33, "[f\u0660\u0661]", "\u0660\u0663"}};
    for (Object[] c : cases) {
      Assertions.assertEquals(c[2],
          Jsonata.jsonata("$fromMillis(" + c[0] + ", \"" + c[1] + "\")").evaluate(null), c[0] + " " + c[1]);
    }
  }

  @Test
  public void testToMillisFractionalSeconds() {
    String[][] cases = {{"5", "500"}, {"05", "50"}, {"029", "29"}, {"123456", "123"}};
    for (String[] c : cases) {
      for (String marker : new String[] {"[f1]", "[f01]", "[f001]"}) {
        Assertions.assertEquals(BASE + Long.parseLong(c[1]),
            toMillis("2020-09-09 00:00:00." + c[0], "[Y0001]-[M01]-[D01] [H01]:[m01]:[s01]." + marker), c[0] + " " + marker);
      }
    }
  }

  @Test
  public void testToMillisDayOfYearWithTime() {
    Assertions.assertEquals(1709210096000L,
        toMillis("2024-060T12:34:56", "[Y0001]-[d001]T[H01]:[m01]:[s01]"));
    JException e = Assertions.assertThrows(JException.class,
        () -> toMillis("2024-060T34:56", "[Y0001]-[d001]T[m01]:[s01]"));
    Assertions.assertEquals("D3136", e.getError());
  }

  @Test
  public void testToMillisNamesInAnyCase() {
    Assertions.assertEquals(1209254400000L, toMillis("27 APRIL 2008", "[D1] [MN] [Y0001]"));
    Assertions.assertEquals(1209254400000L, toMillis("27 april 2008", "[D1] [Mn] [Y0001]"));
    Assertions.assertEquals(1328140800000L, toMillis("2 FEB 2012", "[D1] [MN,3-3] [Y0001]"));
    Assertions.assertEquals(1522627200000L, toMillis("MONDAY 2 APRIL 2018", "[FN] [D1] [MN] [Y0001]"));
    Assertions.assertEquals(1522677600000L, toMillis("2 April 2018 2 Pm", "[D1] [MNn] [Y0001] [h] [P]"));
  }

  @Test
  public void testToMillisThreeDigitOffset() {
    Assertions.assertEquals(BASE + 19800000L,
        toMillis("2020-09-09 00:00:00 -530", "[Y0001]-[M01]-[D01] [H01]:[m01]:[s01] [Z001]"));
  }

  @Test
  public void testToMillisRoundHundredsInWords() {
    String pic = "[dwo] day of [Y]";
    Assertions.assertEquals(1523318400000L, toMillis("one hundredth day of 2018", pic));
    Assertions.assertEquals(1531958400000L, toMillis("two hundredth day of 2018", pic));
    Assertions.assertEquals(1540598400000L, toMillis("three hundredth day of 2018", pic));
    Assertions.assertEquals(1523404800000L, toMillis("one hundred and first day of 2018", pic));
  }

  @Test
  public void testFromMillisTimezoneIgnoresOrdinal() {
    Assertions.assertEquals("+05:30", Jsonata.jsonata("$fromMillis(0, '[Z01:01o]', '+0530')").evaluate(null));
    Assertions.assertEquals("GMT-05", Jsonata.jsonata("$fromMillis(0, '[z01o]', '-0500')").evaluate(null));
  }

  @Test
  public void testToMillisAdjacentNumbersAndWidths() {
    String[][] cases = {
        {"20180821234567", "[Y0001][d001][H01][m01][s01][f01]", "1521808496700"},
        {"2018082103336", "[Y0001][d001][H01][m01][s01]", "1521801216000"},
        {"20180323+0530103336", "[Y0001][M01][D01][Z0001][H01][m01][s01]", "1521781416000"},
        {"20180323-05:301033", "[Y0001][M01][D01][Z][H01][m01]", "1521820980000"},
        {"20180323-051033", "[Y0001][M01][D01][Z01][H01][m01]", "1521819180000"},
        {"20180323103361736", "[Y0001][M01][D01][H01][m01][f001][s01]", "1521801216617"},
        {"2018 003 023", "[Y0001] [M001] [D001]", "1521763200000"},
        {"23 May 2018", "[D] [MNn,3-4] [Y]", "1527033600000"},
        {"23 September 2018", "[D] [MNn,*-9] [Y]", "1537660800000"},
        {"Friday 23 March 2018", "[FNn,3-9] [D] [MNn] [Y]", "1521763200000"},
        // a single digit does not fix the width
        {"20180323", "[Y][M][D]", "1521763200000"}};
    for (String[] c : cases) {
      Assertions.assertEquals(Long.parseLong(c[2]), toMillis(c[0], c[1]), c[1]);
    }
  }

  @Test
  public void testToMillis12HourTimeOnly() {
    // no date and no am/pm: today, in the morning
    long millis = (Long) toMillis("7", "[h]");
    Assertions.assertEquals(7 * 3600000L, Math.floorMod(millis, 86400000L));
  }

  @Test
  public void testFromMillisWidthsAndBrackets() {
    Object[][] cases = {
        {1521801216617L, "[D] [MNn,*-3] [Y]", "23 Mar 2018"},
        {1521801216617L, "[MNn,3] [FNn,3]", "March Friday"},
        {1521801216617L, "[FN,*-3]", "FRI"},
        {1521801216617L, "[[Y]]", "[Y]"},
        {1521801216617L, "[[[H01]:[m01]]] end]]", "[10:33] end]"},
        {951782400000L, "[X1,2-3] [d01,1-1]", "2000 60"},
        {253402300799999L, "[Y0001] [s01].[f001]", "9999 59.999"}};
    for (Object[] c : cases) {
      Assertions.assertEquals(c[2],
          Jsonata.jsonata("$fromMillis(" + c[0] + ", '" + c[1] + "')").evaluate(null), "" + c[1]);
    }
  }

  @Test
  public void testToMillisOffsetSeparators() {
    String[][] cases = {
        {"+05.30", "[Z00.00]", "1521743400000"},
        {"-05*30", "[Z00*00]", "1521783000000"},
        {"+05(30", "[Z00(00]", "1521743400000"},
        {"+05+30", "[Z00+00]", "1521743400000"},
        {"-05-30", "[Z00-00]", "1521783000000"},
        {"+05|30", "[Z00|00]", "1521743400000"},
        {"+05H30", "[Z00h00]", "1521743400000"},
        {"GMT-05.30", "[z00.00]", "1521783000000"}};
    for (String[] c : cases) {
      Assertions.assertEquals(Long.parseLong(c[2]), toMillis("2018-03-23 " + c[0], "[Y0001]-[M01]-[D01] " + c[1]), c[1]);
    }
    Assertions.assertNull(toMillis("2018-03-23 +0530", "[Y0001]-[M01]-[D01] [Z00.00]"));
    Assertions.assertNull(toMillis("2018-03-23 +05x30", "[Y0001]-[M01]-[D01] [Z00.00]"));
  }

  @Test
  public void testToMillisWordsDirectlyBeforeText() {
    Assertions.assertEquals(36892800000L, toMillis("fourthmarch 1971", "[Dwo][Mn] [Y]"));
    Assertions.assertEquals(1368662400000L, toMillis("SixteenthMay 2013", "[DWwo][MNn] [Y]"));
    Assertions.assertEquals(1709164800000L, toMillis("sixtiethday 2024", "[dwo]day [Y]"));
  }

    @Test
    public void widthModifierLimit() {
        for (String expression : new String[] {
            "$fromMillis(0, '[Y,101]')", "$fromMillis(0, '[Y,600000000]')",
            "$fromMillis(0, '[MNn,3-99999999999]')", "$fromMillis(0, '[f,1-0101]')",
            "$toMillis('2018', '[Y,1-101]')"}) {
            JException e = Assertions.assertThrows(JException.class, () -> Jsonata.jsonata(expression).evaluate(null), expression);
            Assertions.assertEquals("D3142", e.getError());
        }
        Assertions.assertEquals(100, Jsonata.jsonata("$length($fromMillis(0, '[D,0100]'))").evaluate(null));
    }

    // These took a time proportional to the square of the length, or worse
    @Test
    public void toMillisLongText() {
        String ones = "1".repeat(100000);
        String[][] cases = {
            {ones + "x", "[f1][f1]"},
            {"1".repeat(75) + "x", "[f1]".repeat(7)},
            {"a".repeat(70) + "1", "[MNn]".repeat(7)},
            {"one".repeat(40) + "x", "[Dw]".repeat(12)},
            {ones + ones + "x", "[f1]" + ones},
            {"1x", "[Y" + "0.".repeat(100000) + "]"}};
        Assertions.assertTimeout(Duration.ofSeconds(5), () -> {
            for (String[] c : cases) {
                // The text is in the input, since a long string in the expression takes a long time to parse
                Assertions.assertEquals(null, Jsonata.jsonata("$toMillis(timestamp, picture)")
                    .evaluate(Map.of("timestamp", c[0], "picture", c[1])));
            }
            Assertions.assertEquals(200000, Jsonata.jsonata("$length($pad('', 200000, '0.'))").evaluate(null));
        });
    }

    @Test
    public void toMillisLiteralInAnyCase() {
        Assertions.assertEquals(1514764800000L, Jsonata.jsonata("$toMillis('\u00e92018', '\u00c9[Y0001]')").evaluate(null));
        Assertions.assertEquals(null, Jsonata.jsonata("$toMillis('\u017f2018', 's[Y0001]')").evaluate(null));
    }

    @Test
    public void toMillisYearDigits() {
        Assertions.assertEquals(1514764800000L, Jsonata.jsonata("$toMillis('2018')").evaluate(null));
        Assertions.assertEquals(-60589296000000L, Jsonata.jsonata("$toMillis('0050')").evaluate(null));
        for (String timestamp : new String[] {"1", "123", "12345", "999999999", "99999999999999999999"}) {
            JException e = Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("$toMillis('" + timestamp + "')").evaluate(null), timestamp);
            Assertions.assertEquals("D3110", e.getError());
        }
    }

    @Test
    public void toMillisLastDate() {
        Assertions.assertEquals(6249223180800000L, toMillis("two hundred thousand", "[Yw]"));
        Assertions.assertNull(toMillis("three hundred thousand", "[Yw]"));
        Assertions.assertNull(toMillis("one million", "[Yw]"));
    }

    @Test
    public void toMillisOnlyAnUnknownName() {
        long before = System.currentTimeMillis();
        long millis = (Long) toMillis("Am", "[MNn,3-3]");
        Assertions.assertTrue(millis >= before && millis <= System.currentTimeMillis());
        Assertions.assertNull(toMillis("abc", "abc"));
    }

    @Test
    public void widthWithoutMaximum() {
        Assertions.assertEquals("MMXVIII", Jsonata.jsonata("$fromMillis(1521801216168, '[YI,2]')").evaluate(null));
        Assertions.assertEquals("MMXVIII", Jsonata.jsonata("$fromMillis(1521801216168, '[YI,2-*]')").evaluate(null));
        Assertions.assertEquals("XVIII", Jsonata.jsonata("$fromMillis(1521801216168, '[YI,2-2]')").evaluate(null));
        Assertions.assertEquals("two thousand and eighteen", Jsonata.jsonata("$fromMillis(1521801216168, '[Yw,3]')").evaluate(null));
        Assertions.assertEquals("18", Jsonata.jsonata("$fromMillis(1521801216168, '[Y,2]')").evaluate(null));
        Assertions.assertEquals("18", Jsonata.jsonata("$fromMillis(1521801216168, '[Y,2-*]')").evaluate(null));
        Assertions.assertEquals("1", Jsonata.jsonata("$fromMillis(1521801216168, '[f,*]')").evaluate(null));
        Assertions.assertEquals("1", Jsonata.jsonata("$fromMillis(1521801216168, '[f1,*-*]')").evaluate(null));
        Assertions.assertEquals("168", Jsonata.jsonata("$fromMillis(1521801216168, '[f]')").evaluate(null));
        Assertions.assertEquals("168", Jsonata.jsonata("$fromMillis(1521801216168, '[f,3-3]')").evaluate(null));
        Assertions.assertEquals("168", Jsonata.jsonata("$fromMillis(1521801216168, '[f001,*]')").evaluate(null));
    }

    @Test
    public void toMillisAmWithoutHour() {
        Assertions.assertEquals(1527811200000L, toMillis("2018-06 am", "[Y]-[M] [P]"));
        Assertions.assertEquals(1514764800000L, toMillis("2018 AM", "[Y] [P]"));
        Assertions.assertEquals(1527897600000L, toMillis("2018-06-02 am", "[Y]-[M]-[D] [P]"));
        Assertions.assertEquals(1527899400000L, toMillis("2018-06-02 12:30 am", "[Y]-[M]-[D] [h]:[m] [P]"));
        Assertions.assertEquals(1527949800000L, toMillis("2018-06-02 02:30 pm", "[Y]-[M]-[D] [h]:[m] [P]"));
        JException e = Assertions.assertThrows(JException.class, () -> toMillis("2018-06 pm", "[Y]-[M] [P]"));
        Assertions.assertEquals("D3136", e.getError());
    }

    @Test
    public void largeWidths() {
        for (String width : new String[] {"101", "+600", "00600", "99999999999", "\u0666\u0660\u0660", "\u0661-\u0666\u0660\u0660"}) {
            JException e = Assertions.assertThrows(JException.class,
                () -> Jsonata.jsonata("$fromMillis(0, '[D," + width + "]')").evaluate(null), width);
            Assertions.assertEquals("D3142", e.getError());
        }
        Assertions.assertEquals("01", Jsonata.jsonata("$fromMillis(0, '[D,0002]')").evaluate(null));
        Assertions.assertEquals("01", Jsonata.jsonata("$fromMillis(0, '[D,\u0662]')").evaluate(null));
    }

    @Test
    public void unicodeSpaces() {
        for (String space : new String[] {" ", "\t", "\u00a0", "\u2009", "\u3000", "\ufeff"}) {
            Assertions.assertEquals("23", Jsonata.jsonata("$fromMillis(1521801216617, '[" + space + "D01" + space + "]')").evaluate(null));
            Assertions.assertEquals(1514764800000L, toMillis("2018", "[Y" + space + "]"));
            Assertions.assertEquals(12, Jsonata.jsonata("$parseInteger('" + space + "12', '0')").evaluate(null));
            Assertions.assertEquals(121, Jsonata.jsonata("$parseInteger('one" + space + "hundred" + space + "and" + space + "twenty-one', 'w')").evaluate(null));
        }
        Assertions.assertEquals(1234, Jsonata.jsonata("$parseInteger('1\u00a0234', '#\u00a0##0')").evaluate(null));
    }

    @Test
    public void largeOffsets() {
        Assertions.assertEquals(1512615600000L, toMillis("2018-01-01 +597:00", "[Y]-[M]-[D] [Z]"));
        Assertions.assertEquals(1518033600000L, toMillis("2018-01-01 GMT-908:00", "[Y]-[M]-[D] [z]"));
    }

    @Test
    public void fromMillisOutOfRange() {
        for (String args : new String[] {"8640000000000001", "-8640000000000001, '[Y]'", "1e20", "1e20, '[Y]', '+0100'",
            "-1e20, '[Y]', '-0100'", "8640000000000000, '[Y]', '+0100'"}) {
            Assertions.assertNull(Jsonata.jsonata("$fromMillis(" + args + ")").evaluate(null), args);
        }
        Assertions.assertEquals("275760", Jsonata.jsonata("$fromMillis(8640000000000000, '[Y]')").evaluate(null));
        Assertions.assertEquals("-271821", Jsonata.jsonata("$fromMillis(-8640000000000000, '[Y]')").evaluate(null));
        // an invalid picture is still an error
        Assertions.assertThrows(JException.class, () -> Jsonata.jsonata("$fromMillis(1e20, '[q]')").evaluate(null));
    }

    @Test
    public void toMillisYearOutOfRange() {
        String[][] cases = {
            {"275761", "[Y000000]"},
            {"300000000", "[Y000000000]"},
            {"999999999", "[Y000000000]"},
            {"1000000000", "[Y0000000000]"},
            {"99999999999", "[Y00000000000]"},
            {"1000000000-02", "[Y0000000000]-[M01]"},
            {"999999999-082", "[Y000000000]-[d001]"},
            {"1000000000-082", "[Y0000000000]-[d001]"},
            {"one trillion", "[Yw]"},
            {"four billion, two hundred and ninety-four million, nine hundred and sixty-nine thousand, three hundred and fourteen", "[Yw]"}};
        for (String[] c : cases) {
            Assertions.assertNull(toMillis(c[0], c[1]), c[0]);
        }
        Assertions.assertEquals(8639977881600000L, toMillis("275760", "[Y000000]"));
        Assertions.assertEquals(8639977881600000L, toMillis("275760-001", "[Y000000]-[d001]"));
        Assertions.assertEquals(1514764800000L, toMillis("two thousand and eighteen", "[Yw]"));
    }

    @Test
    public void fromMillisBeyondLong() {
        BigInteger big = BigInteger.ONE.shiftLeft(64); // the low 64 bits are 0
        for (Number n : new Number[] {big, big.negate(), new BigDecimal(big), BigInteger.TEN.pow(400)}) {
            Assertions.assertNull(Jsonata.jsonata("$fromMillis(x)").evaluate(Map.of("x", n)), "" + n);
            Assertions.assertNull(Jsonata.jsonata("$fromMillis(x, '[Y]')").evaluate(Map.of("x", n)), "" + n);
        }
        Assertions.assertEquals("1970-01-01T00:00:00.001Z",
            Jsonata.jsonata("$fromMillis(x)").evaluate(Map.of("x", BigInteger.ONE)));
    }

    @Test
    public void veryLargeOffsets() {
        Assertions.assertEquals(-127334257200000L, toMillis("2018-01-01 +35791395:00", "[Y]-[M]-[D] [Z]"));
        Assertions.assertEquals(130363786800000L, toMillis("2018-01-01 -35791395:00", "[Y]-[M]-[D] [Z]"));
        Assertions.assertEquals(-8638485235200000L, toMillis("2018-01-01 GMT+2400000000:00", "[Y]-[M]-[D] [z]"));
        Assertions.assertEquals(-3599998485235200000L, toMillis("2018-01-01 +1000000000000:00", "[Y]-[M]-[D] [Z]"));
        // the result doesn't fit in a long
        for (String zone : new String[] {"+10000000000000:00", "-10000000000000:00", "+00:999999999999999",
            "+99999999999999999999:00", "-" + "9".repeat(400) + ":00"}) {
            Assertions.assertNull(toMillis("2018-01-01 " + zone, "[Y]-[M]-[D] [Z01:01]"), zone);
        }
    }
}
