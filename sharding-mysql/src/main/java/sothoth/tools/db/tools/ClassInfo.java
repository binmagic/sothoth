package sothoth.tools.db.tools;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by admin on 2019/5/21.
 */
public class ClassInfo
{

    private Class<?> type = null;

    private int modifiers;

    private FieldInfo[] fieldInfoArray;

    private List<FieldInfo> fieldInfoList = new ArrayList<>();

    private Map<String, FieldInfo> fieldInfoMap = new HashMap<>();

    private Map<Class<? extends Annotation>, Annotation> annotationMap = new ConcurrentHashMap<>();

    private ClassInfo()
    {
    }

    public static ClassInfo from(String className)
    {
        try
        {
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            return from(Class.forName(className, true, classLoader));
        }
        catch (ClassNotFoundException e)
        {
            throw new RuntimeException(e);
        }
    }

    public static ClassInfo from(Class<?> type)
    {
        return parse(type);
    }

    private static ClassInfo parse(Class<?> type)
    {
        ClassInfo classInfo = new ClassInfo();

        classInfo.type = type;
        classInfo.modifiers = type.getModifiers();

        findFiledInfo(type, classInfo);
        return classInfo;
    }

    public static void findFiledInfo(Class<?> type, ClassInfo classInfo)
    {
        if (type.getSuperclass() != null && !type.getSuperclass().getClass().isAssignableFrom(Object.class))
        {
            findFiledInfo(type.getSuperclass(), classInfo);
        }

        Field[] declaredFields = type.getDeclaredFields();
        for (Field field : declaredFields)
        {
            FieldInfo fieldInfo = new FieldInfo(field);
            classInfo.fieldInfoList.add(fieldInfo);
            classInfo.fieldInfoMap.put(fieldInfo.getFieldName(), fieldInfo);
        }
    }

    public boolean isPublic()
    {
        return Modifier.isPublic(modifiers);
    }

    public boolean isAbstract()
    {
        return Modifier.isAbstract(modifiers);
    }

    public boolean isInterface()
    {
        return Modifier.isInterface(modifiers);
    }

    public boolean isEnum()
    {
        return Annotation.class.isAssignableFrom(type);
    }

    public int getModifiers()
    {
        return modifiers;
    }

    public void setModifiers(int modifiers)
    {
        this.modifiers = modifiers;
    }

    public FieldInfo[] getFieldInfoArray()
    {
        return fieldInfoArray;
    }

    public void setFieldInfoArray(FieldInfo[] fieldInfoArray)
    {
        this.fieldInfoArray = fieldInfoArray;
    }

    public Class<?> getType()
    {
        return type;
    }

    public void setType(Class<?> type)
    {
        this.type = type;
    }

    public String getTableName()
    {
        return type.getSimpleName();
    }

    public List<FieldInfo> getFieldInfoList()
    {
        return fieldInfoList;
    }

    public void setFieldInfoList(List<FieldInfo> fieldInfoList)
    {
        this.fieldInfoList = fieldInfoList;
    }

    public Map<String, FieldInfo> getFieldInfoMap()
    {
        return fieldInfoMap;
    }

    public void setFieldInfoMap(Map<String, FieldInfo> fieldInfoMap)
    {
        this.fieldInfoMap = fieldInfoMap;
    }

    public <T extends Annotation> T getAnnotation(Class<T> annotationType)
    {
        if (annotationType == null)
        {
            return null;
        }

        T t = (T)annotationMap.get(annotationType);
        if (t != null)
        {
            return t;
        }

        Class<?> clazz = type;
        while (true)
        {
            t = clazz.getDeclaredAnnotation(annotationType);
            if (t != null)
            {
                annotationMap.put(annotationType, t);
                return t;
            }

            clazz = clazz.getSuperclass();
            if (clazz == null || Object.class.equals(clazz) || clazz.getClass().isAssignableFrom(Object.class))
            {
                return null;
            }
        }
    }

    public Object newInstance()
    {
        try
        {
            Constructor constructor = type.getConstructor();
            if (!constructor.canAccess(null))
            {
                constructor.setAccessible(true);
            }
            return constructor.newInstance();
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    public Object newInstance(Object... param)
    {
        try
        {
            Class[] classes = new Class[param.length];
            for (int i = 0; i < param.length; i++)
            {
                classes[i] = param[i].getClass();
            }
            Constructor constructor = type.getConstructor(classes);
            if (!constructor.canAccess(null))
            {
                constructor.setAccessible(true);
            }
            return constructor.newInstance(param);
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }

}
