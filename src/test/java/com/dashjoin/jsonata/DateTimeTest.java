package com.dashjoin.jsonata;

import java.util.HashMap;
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

  // jsonata-js/jsonata#856
  @Test
  public void testFormatNegativeTimezoneWithMinutes() {
    assertFormatted(0, "[H01]:[m01] [Z]", "-0330", "20:30 -03:30");
    assertFormatted(0, "[H01]:[m01] [Z0]", "-0330", "20:30 -3:30");
    assertFormatted(0, "[H01]:[m01] [Z0000]", "-0330", "20:30 -0330");
    assertFormatted(0, "[H01]:[m01] [Z01]", "-0030", "23:30 -00:30");
    assertFormatted(0, "[H01]:[m01] [z0]", "-0030", "23:30 GMT-0:30");
    assertFormatted(0, "[H01]:[m01] [Z0]", "-0300", "21:00 -3");
    assertFormatted(0, "[H01]:[m01] [Z0]", "+0530", "05:30 +5:30");
    assertFormatted(0, "[H01]:[m01] [Z01:01t]", "0000", "00:00 Z");
  }

  // jsonata-js/jsonata#856
  @Test
  public void testParseTimezoneWithMinutes() {
    assertParsed("00:00 -03:30", "[H01]:[m01] [Z]", "03:30");
    assertParsed("00:00 GMT-03:30", "[H01]:[m01] [z]", "03:30");
    assertParsed("00:00 -00:30", "[H01]:[m01] [Z]", "00:30");
    assertParsed("00:00 -0330", "[H01]:[m01] [Z0001]", "03:30");
    assertParsed("00:00 -330", "[H01]:[m01] [Z001]", "03:30");
    assertParsed("00:00 -3:30", "[H01]:[m01] [Z0]", "03:30");
    assertParsed("00:00 -03", "[H01]:[m01] [Z01]", "03:00");
    assertParsed("05:30 +05:30", "[H01]:[m01] [Z]", "00:00");
    assertParsed("05:30 +530", "[H01]:[m01] [Z001]", "00:00");
    Assertions.assertNull(parse("2020-01-01 00:00 -3:3", "[Y0001]-[M01]-[D01] [H01]:[m01] [Z0]"));
  }

  // jsonata-js/jsonata#904
  @Test
  public void testParseDayOfYearWithTime() {
    Assertions.assertEquals(1580551200000L, parse("2020-32nd 10:00", "[Y0001]-[d1o] [H01]:[m01]"));
    Assertions.assertEquals(1709210096000L, parse("2024-060T12:34:56", "[Y0001]-[d001]T[H01]:[m01]:[s01]"));
    Assertions.assertEquals(1709164800000L, parse("2024-060", "[Y0001]-[d001]"));
    JException ex = Assertions.assertThrows(JException.class,
        () -> parse("2024-060T34:56", "[Y0001]-[d001]T[m01]:[s01]"));
    Assertions.assertEquals("D3136", ex.getError());
  }

  // jsonata-js/jsonata#875
  @Test
  public void testParseNamesInAnyCase() {
    Assertions.assertEquals(1209254400000L, parse("27 April 2008", "[D1] [MNn] [Y0001]"));
    Assertions.assertEquals(1209254400000L, parse("27 APRIL 2008", "[D1] [MN] [Y0001]"));
    Assertions.assertEquals(1209254400000L, parse("27 april 2008", "[D1] [Mn] [Y0001]"));
    Assertions.assertEquals(1328140800000L, parse("2 FEB 2012", "[D1] [MN,3-3] [Y0001]"));
    Assertions.assertEquals(1522627200000L, parse("MONDAY 2 APRIL 2018", "[FN] [D1] [MN] [Y0001]"));
    Assertions.assertEquals(1522159380000L, parse("27 MARCH 2018 2:03 Pm", "[D1] [MN] [Y0001] [h]:[m01] [PN]"));
  }

  // jsonata-js/jsonata#855
  @Test
  public void testFormatFractionalSeconds() {
    assertFormatted(1033, "[s].[f01]", null, "01.03");
    assertFormatted(1500, "[s].[f01]", null, "01.50");
    assertFormatted(59999, "[s].[f01]", null, "59.99");
    assertFormatted(-1, "[s].[f01]", null, "59.99");
    assertFormatted(1033, "[s].[f001]", null, "01.033");
    assertFormatted(1033, "[s].[f000001]", null, "01.033000");
    assertFormatted(1000, "[s].[f]", null, "01.0");
    assertFormatted(1005, "[s].[f1]", null, "01.005");
    assertFormatted(1500, "[s].[f1]", null, "01.5");
    assertFormatted(1050, "[s].[f1,1-1]", null, "01.0");
    assertFormatted(1033, "[s].[f1,4]", null, "01.0330");
    assertFormatted(1033, "[s].[f01,*-3]", null, "01.033");
    assertFormatted(1500, "[s].[f01,*-3]", null, "01.50");
    assertFormatted(1033, "[s].[f0#]", null, "01.03");
    assertFormatted(1500, "[s].[f0#]", null, "01.5");
    assertFormatted(1123, "[s].[f0,0,0,*]", null, "01.1,2,3");
    assertFormatted(1123, "[s].[f0;00]", null, "01.1;23");
    assertFormatted(1033, "[s].[f\u0660\u0661]", null, "01.\u0660\u0663");
    assertFormatted(1033, "[s].[fI]", null, "01.XXXIII");
  }

  @Test
  public void testParseFractionalSeconds() {
    String picture = "[Y0001]-[M01]-[D01]T[H01]:[m01]:[s01].[f1]Z";
    Assertions.assertEquals(1577836800500L, parse("2020-01-01T00:00:00.5Z", picture));
    Assertions.assertEquals(1577836800050L, parse("2020-01-01T00:00:00.05Z", picture));
    Assertions.assertEquals(1577836800005L, parse("2020-01-01T00:00:00.005Z", picture));
    Assertions.assertEquals(1577836800123L, parse("2020-01-01T00:00:00.123456Z", picture));
  }

  private static void assertFormatted(long millis, String picture, String timezone, String expected) {
    Jsonata expr = Jsonata.jsonata("$fromMillis(millis, picture, timezone)");
    Map<String, Object> data = new HashMap<>();
    data.put("millis", millis);
    data.put("picture", picture);
    if (timezone != null)
      data.put("timezone", timezone);
    Assertions.assertEquals(expected, expr.evaluate(data), picture);
  }

  private static void assertParsed(String time, String picture, String expectedUtc) {
    Object millis = parse("2020-01-01 " + time, "[Y0001]-[M01]-[D01] " + picture);
    Object expected = Jsonata.jsonata("$toMillis($)").evaluate("2020-01-01T" + expectedUtc + ":00.000Z");
    Assertions.assertEquals(expected, millis, time + " " + picture);
  }

  private static Object parse(String timestamp, String picture) {
    return Jsonata.jsonata("$toMillis(timestamp, picture)").evaluate(Map.of("timestamp", timestamp, "picture", picture));
  }
}
