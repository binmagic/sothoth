package sothoth.ocean.repository;

import meta.common.util.ClassUtils;
import meta.common.util.debug.Validators;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PartialUpdate<T>
{
    private final Object id;
    private final T value;
    private final Class<T> javaType;
    private final List<PropertyUpdate> propertyUpdates = new ArrayList<>();

    private PartialUpdate(Class<T> javaType, Object id, T value, List<PropertyUpdate> propertyUpdates)
    {
        this.javaType = javaType;
        this.id = id;
        this.value = value;
        this.propertyUpdates.addAll(propertyUpdates);
    }

    @SuppressWarnings("unchecked")
    public PartialUpdate(Object id, Class<T> javaType)
    {

        Validators.requireNotNull(id, "Id must not be null!");
        Validators.requireNotNull(javaType, "javaType must not be null!");

        this.id = id;
        this.javaType = (Class<T>)ClassUtils.getUserClass(javaType);
        this.value = null;
    }

    @SuppressWarnings("unchecked")
    public PartialUpdate(Object id, T value)
    {
        Validators.requireNotNull(id, "Id must not be null!");
        Validators.requireNotNull(value, "Value must not be null!");

        this.id = id;
        this.javaType = (Class<T>)ClassUtils.getUserClass(value.getClass());
        this.value = value;
    }

    public static <S> PartialUpdate<S> newPartialUpdate(Object id, Class<S> targetType)
    {
        return new PartialUpdate<>(id, targetType);
    }

    public T getValue()
    {
        return value;
    }

    public PartialUpdate<T> set(String property, Object value)
    {
        Validators.requireNotEmpty(property, "property to set must not be null or empty!");
        this.propertyUpdates.add(new PropertyUpdate(UpdateCommand.SET, property, value));
        return this;
    }

    public PartialUpdate<T> del(String path)
    {
        Validators.requireNotEmpty(path, "property to remove must not be null or empty!");
        this.propertyUpdates.add(new PropertyUpdate(UpdateCommand.DEL, path));
        return this;
    }

    public PartialUpdate<T> inc(String property, long value)
    {
        Validators.requireNotEmpty(property, "property to remove must not be null or empty!");
        this.propertyUpdates.add(new PropertyUpdate(UpdateCommand.INC, property, value));
        return this;
    }

    public Class<T> getJavaType()
    {
        return javaType;
    }

    public Object getId()
    {
        return id;
    }

    public List<PropertyUpdate> getPropertyUpdates()
    {
        return Collections.unmodifiableList(propertyUpdates);
    }

    public static class PropertyUpdate
    {
        private UpdateCommand cmd;
        private String propertyName;
        private Object value;

        public PropertyUpdate(UpdateCommand cmd, String propertyName)
        {
            this.cmd = cmd;
            this.propertyName = propertyName;
        }

        public PropertyUpdate(UpdateCommand cmd, String propertyName, Object value)
        {
            this.cmd = cmd;
            this.propertyName = propertyName;
            this.value = value;
        }

        public UpdateCommand getCmd()
        {
            return cmd;
        }

        public String getPropertyName()
        {
            return propertyName;
        }

        public Object getValue()
        {
            return value;
        }
    }

    public enum UpdateCommand
    {
        SET,
        DEL,
        INC
    }
}
