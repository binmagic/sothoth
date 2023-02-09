package oceangen.visitor;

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

public class ChangeClassName implements Visitor
{
    private String className;

    public String getClassName()
    {
        return this.className;
    }

    public static String get(Type type)
    {
        ChangeClassName className = new ChangeClassName();
        type.accept(className);
        return className.getClassName();
    }

    @Override
    public void visit(TypeInt type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<Integer>";
    }

    @Override
    public void visit(TypeFloat type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<Float>";
    }

    @Override
    public void visit(TypeBool type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<Boolean>";
    }

    @Override
    public void visit(TypeString type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<String>";
    }

    @Override
    public void visit(TypeOctets type)
    {
        this.className = "sothoth.ocean.base.Change";
    }

    @Override
    public void visit(TypeList type)
    {
        this.className = "sothoth.ocean.base.Change";
    }

    @Override
    public void visit(TypeSet type)
    {
        this.className = String.format("sothoth.ocean.base.change.BasicChange<%s>", BoxingName.get(type.getValueType()));
    }

    @Override
    public void visit(TypeMap type)
    {
        this.className = String.format("sothoth.ocean.base.change.MapChange<%s, %s>", BoxingName.get(type.getKeyType()), BoxingName.get(type.getValueType()));
    }

    @Override
    public void visit(Bean type)
    {
        this.className = "sothoth.ocean.base.Change";
    }

    @Override
    public void visit(TypeEnum type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeByte type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<Byte>";
    }

    @Override
    public void visit(TypeShort type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<Short>";
    }

    @Override
    public void visit(TypeLong type)
    {
        this.className = "sothoth.ocean.base.change.BasicChange<Long>";
    }

    @Override
    public void visit(TypeAny type)
    {
        this.className = String.format("sothoth.ocean.base.change.BasicChange<%s>", type.getName());
    }
}
