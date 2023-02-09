package oceangen.types;

import java.util.HashMap;
import java.util.Map;

import oceangen.visitor.Visitor;

public abstract class Type
{
    private static final Map<String, Type> TYPE_MAP = new HashMap<>();

    public static void add(Type type)
    {
        if (TYPE_MAP.put(type.getName(), type) != null)
        {
            throw new RuntimeException("duplicate type: " + type.getName());
        }
    }

    public static Type get(String typeName, String keyType, String valueType)
    {
        Type type = TYPE_MAP.get(typeName);
        if (type == null)
        {
            throw new RuntimeException("unknown type : " + typeName);
        }
        return type.prepare(keyType, valueType);
    }

    public static void checkType(String name)
    {
        if (!TYPE_MAP.containsKey(name))
        {
            throw new RuntimeException("unknown type: " + name);
        }
    }

    public static boolean existType(String name)
    {
        return TYPE_MAP.containsKey(name);
    }

    public abstract String getName();

    public abstract boolean isBasicType();

    public abstract void accept(Visitor visitor);

    public boolean isBean()
    {
        return false;
    }

    public Type prepare(String keyType, String valueType)
    {
        if (keyType != null && keyType.length() > 0)
        {
            throw new RuntimeException(getName() + " type does not need a key");
        }

        if (valueType != null && valueType.length() > 0)
        {
            throw new RuntimeException(getName() + " type does not need a value");
        }

        return this;
    }

    static
    {
        add(new TypeBool());
        add(new TypeByte());
        add(new TypeShort());
        add(new TypeInt());
        add(new TypeLong());
        add(new TypeFloat());
        add(new TypeString());
        add(new TypeOctets());
        add(new TypeList());
        add(new TypeSet());
        add(new TypeMap());
    }
}
