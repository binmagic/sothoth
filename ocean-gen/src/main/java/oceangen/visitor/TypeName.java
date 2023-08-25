package oceangen.visitor;

import oceangen.OceanGenManager;
import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.TypeAny;
import oceangen.types.TypeBool;
import oceangen.types.TypeByte;
import oceangen.types.TypeEnum;
import oceangen.types.TypeFloat;
import oceangen.types.TypeInt;
import oceangen.types.TypeList;
import oceangen.types.TypeLong;
import oceangen.types.TypeMap;
import oceangen.types.TypeOctets;
import oceangen.types.TypeSet;
import oceangen.types.TypeShort;
import oceangen.types.TypeString;

public class TypeName implements Visitor
{
    private String typeName;

    public static String get(Type type)
    {
        TypeName typeName = new TypeName();
        type.accept(typeName);
        return typeName.getTypeName();
    }

    public String getTypeName()
    {
        return this.typeName;
    }

    @Override
    public void visit(TypeInt type)
    {
        this.typeName = "int";
    }

    @Override
    public void visit(TypeFloat type)
    {
        this.typeName = "float";
    }

    @Override
    public void visit(TypeBool type)
    {
        this.typeName = "boolean";
    }

    @Override
    public void visit(TypeString type)
    {
        this.typeName = "String";
    }

    @Override
    public void visit(TypeOctets type)
    {
        String packageParent = OceanGenManager.getInstance().getPackageParent();
        if (null == packageParent || packageParent.isEmpty())
        {
            this.typeName = "common.Octets";
        }
        else
        {
            this.typeName = "meta.common.io.Octets";
        }
    }

    @Override
    public void visit(TypeList type)
    {
        this.typeName = "java.util.ArrayList<" + BoxingName.get(type.getValueType()) + ">";
    }

    @Override
    public void visit(TypeSet type)
    {
        this.typeName = "java.util.HashSet<" + BoxingName.get(type.getValueType()) + ">";
    }

    @Override
    public void visit(TypeMap type)
    {
        this.typeName = "java.util.HashMap<" + BoxingName.get(type.getKeyType()) + ", " + BoxingName.get(type.getValueType()) + ">";
    }

    @Override
    public void visit(Bean type)
    {
        String parent = OceanGenManager.getInstance().getPackageParent();
        if (parent == null || parent.isEmpty())
        {
            this.typeName = "ocean.bean." + type.getName();
        }
        else
        {
            this.typeName = parent + ".ocean.bean." + type.getName();
        }
    }

    @Override
    public void visit(TypeEnum type)
    {
        this.typeName = TypeName.get(type.getValueType());
    }

    @Override
    public void visit(TypeByte type)
    {
        this.typeName = "byte";
    }

    @Override
    public void visit(TypeShort type)
    {
        this.typeName = "short";
    }

    @Override
    public void visit(TypeLong type)
    {
        this.typeName = "long";
    }

    @Override
    public void visit(TypeAny type)
    {
        this.typeName = type.getName();
    }
}
