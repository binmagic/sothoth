package sothoth.ocean.db.mongodb.value;

public class ValueTranslator
{
    public static boolean isNeedTranslate(Class<?> clazz)
    {
        return clazz.equals(String.class) || clazz.equals(Integer.class) || clazz.equals(Long.class) || clazz.equals(Boolean.class);
    }

    @SuppressWarnings("checkstyle:ReturnCount")
    public static Class<? extends Value<?, ?>> translateClass(Class<?> keyClass, Class<?> clazz)
    {
        if (keyClass.equals(String.class))
        {
            if (clazz.equals(String.class))
            {
                return StringStringValue.class;
            }
            if (clazz.equals(Integer.class))
            {
                return StringIntValue.class;
            }
            if (clazz.equals(Long.class))
            {
                return StringLongValue.class;
            }
            if (clazz.equals(Boolean.class))
            {
                return StringBoolValue.class;
            }
        }
        if (keyClass.equals(Integer.class))
        {
            if (clazz.equals(String.class))
            {
                return IntStringValue.class;
            }
            if (clazz.equals(Integer.class))
            {
                return IntIntValue.class;
            }
            if (clazz.equals(Long.class))
            {
                return IntLongValue.class;
            }
            if (clazz.equals(Boolean.class))
            {
                return IntBoolValue.class;
            }
        }
        if (keyClass.equals(Long.class))
        {
            if (clazz.equals(String.class))
            {
                return LongStringValue.class;
            }
            if (clazz.equals(Integer.class))
            {
                return LongIntValue.class;
            }
            if (clazz.equals(Long.class))
            {
                return LongLongValue.class;
            }
            if (clazz.equals(Boolean.class))
            {
                return LongBoolValue.class;
            }
        }
        return null;
    }

    public static Object translateValue(Object key, Object value, long lastUptime)
    {
        if (value instanceof String)
        {
            if (key instanceof Integer)
            {
                value = new IntStringValue((Integer)key, (String)value, lastUptime);
            }
            else if (key instanceof Long)
            {
                value = new LongStringValue((Long)key, (String)value, lastUptime);
            }
            else if (key instanceof String)
            {
                value = new StringStringValue((String)key, (String)value, lastUptime);
            }
        }
        else if (value instanceof Integer)
        {
            if (key instanceof Integer)
            {
                value = new IntIntValue((Integer)key, (Integer)value, lastUptime);
            }
            else if (key instanceof Long)
            {
                value = new LongIntValue((Long)key, (Integer)value, lastUptime);
            }
            else if (key instanceof String)
            {
                value = new StringIntValue((String)key, (Integer)value, lastUptime);
            }
        }
        else if (value instanceof Long)
        {
            if (key instanceof Integer)
            {
                value = new IntLongValue((Integer)key, (Long)value, lastUptime);
            }
            else if (key instanceof Long)
            {
                value = new LongLongValue((Long)key, (Long)value, lastUptime);
            }
            else if (key instanceof String)
            {
                value = new StringLongValue((String)key, (Long)value, lastUptime);
            }
        }
        else if (value instanceof Boolean)
        {
            if (key instanceof Integer)
            {
                value = new IntBoolValue((Integer)key, (Boolean)value, lastUptime);
            }
            else if (key instanceof Long)
            {
                value = new LongBoolValue((Long)key, (Boolean)value, lastUptime);
            }
            else if (key instanceof String)
            {
                value = new StringBoolValue((String)key, (Boolean)value, lastUptime);
            }
        }
        return value;
    }
}
