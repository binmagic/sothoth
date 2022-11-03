package sothoth.ocean.db.mongodb.value;

public class ValueTranslator
{
    public static boolean isNeedTranslate(Class<?> clazz)
    {
        return clazz.equals(String.class) || clazz.equals(Integer.class) || clazz.equals(Long.class);
    }

    public static Class<? extends Value> translate(Class<?> clazz)
    {
        if (clazz.equals(String.class))
        {
            return StringValue.class;
        }
        if (clazz.equals(Integer.class))
        {
            return IntegerValue.class;
        }
        if (clazz.equals(Long.class))
        {
            return LongValue.class;
        }
        return null;
    }

    public static Object translate(Object key, Object value)
    {
        if (value instanceof String)
        {
            value = new StringValue(key, (String)value);
        }
        else if (value instanceof Integer)
        {
            value = new IntegerValue(key, (Integer)value);
        }
        else if (value instanceof Long)
        {
            value = new LongValue(key, (Long)value);
        }
        return value;
    }
}
