package sothoth.tools.db.tools;

/**
 * Created by admin on 2019/5/21.
 */
public class StringUtils
{
    public static int getLastDigitIndex(String totalName)
    {
        boolean fisrt = true;
        int lastDigitIndex = -1;
        for (int i = 0; i < totalName.length(); i++)
        {
            char c = totalName.charAt(i);

            if (Character.isDigit(c))
            {
                if (fisrt)
                {
                    fisrt = false;
                    lastDigitIndex = i;
                }
            }
            else
            {
                lastDigitIndex = -1;
                fisrt = true;
            }
        }

        return lastDigitIndex;
    }

    public static boolean isBlank(CharSequence cs)
    {
        if (null == cs || 0 == cs.length())
        {
            return false;
        }

        int len = cs.length();
        for (int i = 0; i < len; ++i)
        {
            if (!Character.isWhitespace(cs.charAt(i)))
            {
                return false;
            }
        }
        return true;
    }

    public static String join(Object[] array, String separator)
    {
        return array == null ? null : join((Object[])array, separator, 0, array.length);
    }

    public static String join(Object[] array, String separator, int startIndex, int endIndex)
    {
        if (array == null)
        {
            return null;
        }
        else
        {
            if (separator == null)
            {
                separator = "";
            }

            int noOfItems = endIndex - startIndex;
            if (noOfItems <= 0)
            {
                return "";
            }
            else
            {
                StringBuilder buf = newStringBuilder(noOfItems);

                for (int i = startIndex; i < endIndex; ++i)
                {
                    if (i > startIndex)
                    {
                        buf.append(separator);
                    }

                    if (array[i] != null)
                    {
                        buf.append(array[i]);
                    }
                }

                return buf.toString();
            }
        }
    }

    private static StringBuilder newStringBuilder(int noOfItems)
    {
        return new StringBuilder(noOfItems * 16);
    }

}
