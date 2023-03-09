package oceangen.visitor;

import oceangen.Generator;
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

public abstract class AbstractSetter implements Visitor
{
    protected final String varName;
    protected final Generator gen;

    public AbstractSetter(String varName, Generator gen)
    {
        this.varName = varName;
        this.gen = gen;
    }

    @Override
    public void visit(TypeByte type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeShort type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeInt type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeLong type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeFloat type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeBool type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeString type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeOctets type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeList type)
    {
    }

    @Override
    public void visit(TypeSet type)
    {
    }

    @Override
    public void visit(TypeMap type)
    {
    }

    @Override
    public void visit(Bean type)
    {
    }

    @Override
    public void visit(TypeEnum type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeAny type)
    {
        visitBasic(type);
    }

    protected abstract void visitBasic(Type type);
}
