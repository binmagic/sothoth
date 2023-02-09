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

public final class Getter implements Visitor
{
    private final String varName;
    private final Generator gen;

    public Getter(String varName, Generator gen)
    {
        this.varName = varName;
        this.gen = gen;
    }

    @Override
    public void visit(TypeByte type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeShort type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeInt type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeLong type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeFloat type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeBool type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeString type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeOctets type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeList type)
    {
        String funName = "get" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public java.util.List<%s> %s()", BoxingName.get(type.getValueType()), funName);
        gen.println("{");
        gen.addIndent();
        gen.println("return " + varName + "Proxy;");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeSet type)
    {
        String funName = "get" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public java.util.Set<%s> %s()", BoxingName.get(type.getValueType()), funName);
        gen.println("{");
        gen.addIndent();
        gen.println("return " + varName + "Proxy;");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeMap type)
    {
        String funName = "get" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public java.util.Map<%s, %s> %s()", BoxingName.get(type.getKeyType()), BoxingName.get(type.getValueType()), funName);
        gen.println("{");
        gen.addIndent();
        gen.println("return " + varName + "Proxy;");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(Bean type)
    {
        visitType(type);
    }

    @Override
    public void visit(TypeEnum type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeAny type)
    {
        visitType(type);
    }

    private void visitType(Type type)
    {
        String funName = "get" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public %s %s()", TypeName.get(type), funName);
        gen.println("{");
        gen.addIndent();
        gen.println("return " + varName + ";");
        gen.reduceIndent();
        gen.println("}");
    }
}
