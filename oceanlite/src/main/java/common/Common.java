package common;

public final class Common
{
    public static int roundUp(int value)
    {
        if (value > 0x40000000)
        {
            return Integer.MAX_VALUE;
        }

        int newValue = 1;
        while (newValue < value)
        {
            newValue <<= 1;
        }

        return newValue;
    }
}
