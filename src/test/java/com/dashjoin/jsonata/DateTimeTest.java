package com.dashjoin.jsonata;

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
}
