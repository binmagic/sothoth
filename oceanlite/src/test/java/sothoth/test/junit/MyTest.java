package sothoth.test.junit;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameter;
import org.junit.runners.Parameterized.Parameters;

import java.util.Arrays;
import java.util.Collection;

import static org.junit.Assert.assertEquals;

@RunWith(Parameterized.class)
public class MyTest
{
    @Parameter()
    public Object input;
    @Parameter(1)
    public Object expected;

    @Parameters
    public static Collection params()
    {
        return Arrays.asList(new Object[][] {{"1500以下", "0-1500"}, {"100000及以上", "100000-"}, {"1500-1999", "1500-1999"}});
    }

    @Test
    public void test_getSalaryCodeMonth()
    {
        String result = SalaryUtil.getSalaryCodeMonth((String)input);
        assertEquals(expected, result);
    }

    private static class SalaryUtil
    {
        public static String getSalaryCodeMonth(String s)
        {
            switch (s)
            {
                case "1500以下":
                    return "0-1500";
                case "100000及以上":
                    return "100000-";
                case "1500-1999":
                    return "1500-1999";
            }
            return null;
        }
    }
}
