package sothoth.tools.db.tools;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by admin on 2018/12/10.
 */
public class ObjectUtils
{
    @SuppressWarnings("checkstyle:Indentation")
    private static final Class<?>[] PRIMITIVE_TYPES = {int.class, long.class, short.class, float.class, double.class, byte.class, boolean.class, char.class,
            Integer.class, Long.class, Short.class, Float.class, Double.class, Byte.class, Boolean.class, Character.class};

    public static boolean isPrimitiveOrString(Object target)
    {
        if (target instanceof String)
        {
            return true;
        }

        Class<?> classOfPrimitive = target.getClass();
        if (classOfPrimitive.isPrimitive())
        {
            return true;
        }

        for (Class<?> standardPrimitive : PRIMITIVE_TYPES)
        {
            if (standardPrimitive.isAssignableFrom(classOfPrimitive))
            {
                return true;
            }
        }
        return false;
    }

    public static Map<String, Object> toMap(Object obj) throws IllegalAccessException
    {
        List<FieldInfo> fields = ClassInfo.from(obj.getClass()).getFieldInfoList();

        Map<String, Object> map = new HashMap();

        for (FieldInfo fieldInfo : fields)
        {
            Field field = fieldInfo.getField();
            field.setAccessible(true);
            map.put(field.getName(), field.get(obj));
        }

        return map;
    }

    public static void set(Object obj, String fieldName, Object vl) throws NoSuchFieldException, IllegalAccessException
    {
        FieldInfo fieldInfo = ClassInfo.from(obj.getClass()).getFieldInfoMap().get(fieldName);

        if (fieldInfo == null)
        {
            return;
        }

        fieldInfo.getField().setAccessible(true);

        fieldInfo.getField().set(obj, vl);
    }

}
