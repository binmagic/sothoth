package oceangen.visitor;

import oceangen.OceanGenManager;
import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.TypeAny;
import oceangen.types.TypeOctets;
import oceangen.types.TypeBool;
import oceangen.types.TypeByte;
import oceangen.types.TypeEnum;
import oceangen.types.TypeFloat;
import oceangen.types.TypeInt;
import oceangen.types.TypeList;
import oceangen.types.TypeLong;
import oceangen.types.TypeMap;
import oceangen.types.TypeSet;
import oceangen.types.TypeShort;
import oceangen.types.TypeString;

public class BoxingName implements Visitor
{
    private String boxingName;

    public String getBoxingName()
    {
        return this.boxingName;
    }

    public static String get(Type type)
    {
        BoxingName boxingName = new BoxingName();
        type.accept(boxingName);
        return boxingName.getBoxingName();
    }

    @Override
    public void visit(TypeInt type)
    {
        this.boxingName = "Integer";
    }

    @Override
    public void visit(TypeFloat type)
    {
        this.boxingName = "Float";
    }

    @Override
    public void visit(TypeBool type)
    {
        this.boxingName = "Boolean";
    }

    @Override
    public void visit(TypeString type)
    {
        this.boxingName = "String";
    }

    @Override
    public void visit(TypeOctets type)
    {
        String packageParent = OceanGenManager.getInstance().getPackageParent();
        if (null == packageParent || packageParent.isEmpty())
        {
            this.boxingName = "common.Octets";
        }
        else
        {
            this.boxingName = "meta.common.io.Octets";
        }
    }

    @Override
    public void visit(TypeList type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeSet type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeMap type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(Bean type)
    {
        String parent = OceanGenManager.getInstance().getPackageParent();
        if (parent == null || parent.isEmpty())
        {
            this.boxingName = "ocean.bean." + type.getName();
        }
        else
        {
            this.boxingName = parent + ".ocean.bean." + type.getName();
        }
    }

    @Override
    public void visit(TypeEnum type)
    {
        this.boxingName = BoxingName.get(type.getValueType());
    }

    @Override
    public void visit(TypeByte type)
    {
        this.boxingName = "Byte";
    }

    @Override
    public void visit(TypeShort type)
    {
        this.boxingName = "Short";
    }

    @Override
    public void visit(TypeLong type)
    {
        this.boxingName = "Long";
    }

    @Override
    public void visit(TypeAny type)
    {
        this.boxingName = type.getName();
    }
}
