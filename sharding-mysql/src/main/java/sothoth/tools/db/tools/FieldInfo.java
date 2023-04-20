package sothoth.tools.db.tools;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Created by admin on 2019/5/21.
 */
public class FieldInfo
{
    private Field field;

    private String fieldName;

    private Class<?> fieldType;

    private boolean staticField;

    private boolean finalField;

    public FieldInfo(Field field)
    {
        this.field = field;
        this.fieldName = field.getName();
        this.fieldType = field.getType();

        this.staticField = Modifier.isStatic(field.getModifiers());
        this.finalField = Modifier.isFinal(field.getModifiers());
    }

    public boolean isStaticField()
    {
        return staticField;
    }

    public void setStaticField(boolean staticField)
    {
        this.staticField = staticField;
    }

    public boolean isFinalField()
    {
        return finalField;
    }

    public void setFinalField(boolean finalField)
    {
        this.finalField = finalField;
    }

    public Field getField()
    {
        return field;
    }

    public void setField(Field field)
    {
        this.field = field;
    }

    public Class<?> getFieldType()
    {
        return fieldType;
    }

    public void setFieldType(Class<?> fieldType)
    {
        this.fieldType = fieldType;
    }

    public String getFieldName()
    {
        return fieldName;
    }

    public void setFieldName(String fieldName)
    {
        this.fieldName = fieldName;
    }

    public void setValue(Object instance, Object value)
    {
        try
        {
            if (!field.canAccess(instance))
            {
                field.setAccessible(true);
            }
            field.set(instance, value);
        }
        catch (IllegalAccessException realIgnore)
        {
            throw new RuntimeException();
        }
    }

    public Object getValue(Object instance)
    {
        try
        {
            if (!field.canAccess(instance))
            {
                field.setAccessible(true);
            }
            return field.get(instance);
        }
        catch (IllegalAccessException realIgnore)
        {
            return null;
        }
    }

}
