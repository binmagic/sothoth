package oceangen.visitor;

import oceangen.Generator;
import oceangen.types.Bean;
import oceangen.types.TypeAny;
import oceangen.types.TypeOctets;
import oceangen.types.TypeBool;
import oceangen.types.TypeByte;
import oceangen.types.TypeCollection;
import oceangen.types.TypeEnum;
import oceangen.types.TypeFloat;
import oceangen.types.TypeInt;
import oceangen.types.TypeList;
import oceangen.types.TypeLong;
import oceangen.types.TypeMap;
import oceangen.types.TypeSet;
import oceangen.types.TypeShort;
import oceangen.types.TypeString;

public final class Marshal implements Visitor
{
    private String varName;
    private Generator gen;

    public Marshal(String varName, Generator generator)
    {
        this.varName = varName;
        this.gen = generator;
    }

    @Override
    public void visit(TypeInt type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeFloat type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeBool type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeString type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeOctets type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeList type)
    {
        visitCollection(type);
    }

    @Override
    public void visit(TypeSet type)
    {
        visitCollection(type);
    }

    @Override
    public void visit(TypeMap type)
    {
        gen.println("oc.push(" + varName + ".size());");

        gen.println(
            String.format("for (java.util.Map.Entry<%s, %s> entry : %s.entrySet())", BoxingName.get(type.getKeyType()), BoxingName.get(type.getValueType()), varName));
        gen.println("{");
        gen.addIndent();
        gen.println("oc.push(entry.getKey());");
        gen.println("oc.push(entry.getValue());");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(Bean type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeEnum type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeByte type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeShort type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeLong type)
    {
        visitBasic();
    }

    @Override
    public void visit(TypeAny type)
    {
        throw new UnsupportedOperationException();
    }

    private void visitBasic()
    {
        gen.println("oc.push(" + varName + ");");
    }

    private void visitCollection(TypeCollection type)
    {
        gen.println("oc.push(" + varName + ".size());");
        gen.printfln("for (%s  v : %s)", TypeName.get(type.getValueType()), varName);
        gen.println("{");
        gen.addIndent();
        gen.println("oc.push(v);");
        gen.reduceIndent();
        gen.println("}");
    }
}
