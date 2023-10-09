package oceangen.visitor;

import oceangen.Generator;
import oceangen.types.Bean;
import oceangen.types.TypeAny;
import oceangen.types.TypeBool;
import oceangen.types.TypeByte;
import oceangen.types.TypeCollection;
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

import java.util.Arrays;

public final class Unmarshal implements Visitor
{
    private String varName;
    private String varNameWithoutThis;
    private Generator gen;

    public Unmarshal(String varName, Generator generator)
    {
        this.varName = varName;
        this.gen = generator;
        varNameWithoutThis = varName.contains("this.") ? varName.substring(5) : varName;
    }

    @Override
    public void visit(TypeInt type)
    {
        gen.println(varName + " = oc.popInt();");
    }

    @Override
    public void visit(TypeFloat type)
    {
        gen.println(varName + " = oc.popFloat();");
    }

    @Override
    public void visit(TypeBool type)
    {
        gen.println(varName + " = oc.popBoolean();");
    }

    @Override
    public void visit(TypeString type)
    {
        gen.println(varName + " = oc.popString();");
    }

    @Override
    public void visit(TypeOctets type)
    {
        gen.println(varName + " = oc.popOctets();");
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
        gen.println("for (int i = 0, size = oc.popInt(); i < size; ++i)");
        gen.println("{");
        gen.addIndent();
        type.getKeyType().accept(new Define(gen.indent(), "k", gen.getPrintStream()));
        type.getKeyType().accept(new Unmarshal("k", gen));
        type.getValueType().accept(new Define(gen.indent(), "v", Arrays.asList("this", "\"" + varNameWithoutThis + "\"", "k"), gen.getPrintStream()));
        type.getValueType().accept(new Unmarshal("v", gen));
        gen.println(varName + ".put(k, v);");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(Bean type)
    {
        gen.println("oc.pop(" + varName + ");");
    }

    @Override
    public void visit(TypeEnum type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeByte type)
    {
        gen.println(varName + " = oc.popByte();");
    }

    @Override
    public void visit(TypeShort type)
    {
        gen.println(varName + " = oc.popShort();");
    }

    @Override
    public void visit(TypeLong type)
    {
        gen.println(varName + " = oc.popLong();");
    }

    @Override
    public void visit(TypeAny type)
    {
        throw new UnsupportedOperationException();
    }

    private void visitCollection(TypeCollection type)
    {
        gen.println("for (int i = 0, size = oc.popInt(); i < size; ++i)");
        gen.println("{");
        gen.addIndent();
        type.getValueType().accept(new Define(gen.indent(), "v", Arrays.asList("this", "\"" + varNameWithoutThis + "\"", "i"), gen.getPrintStream()));
        type.getValueType().accept(new Unmarshal("v", gen));
        gen.println(varName + ".add(v);");
        gen.reduceIndent();
        gen.println("}");
    }
}
