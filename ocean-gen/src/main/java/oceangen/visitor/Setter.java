package oceangen.visitor;

import oceangen.Generator;
import oceangen.types.Type;
import oceangen.types.TypeAny;

public final class Setter extends AbstractSetter
{
    public Setter(String varName, Generator gen)
    {
        super(varName, gen);
    }

    @Override
    protected void visitBasic(Type type)
    {
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.printfln("if (java.util.Objects.equals(%s, v))", varName);
        gen.println("{");
        gen.addIndent();
        gen.println("return;");
        gen.reduceIndent();
        gen.println("}");
        gen.println("if (Procedure.isInProcedure())");
        gen.println("{");
        gen.addIndent();
        gen.printfln("Transaction.current().addLog(new Field(this, \"%s\")", varName);
        gen.println("{");
        gen.addIndent();
        gen.println("@Override");
        gen.println("public Log createLog()");
        gen.println("{");
        gen.addIndent();
        gen.printfln("return new BasicLog<%s>(this, %s)", BoxingName.get(type), varName);
        gen.println("{");
        gen.addIndent();
        gen.println("@Override");
        gen.println("public void rollback()");
        gen.println("{");
        gen.addIndent();
        gen.printfln("%s = old;", varName);
        gen.reduceIndent();
        gen.println("}");
        gen.reduceIndent();
        gen.println("};");
        gen.reduceIndent();
        gen.println("}");
        gen.reduceIndent();
        gen.println("});");
        gen.reduceIndent();
        gen.println("}");
        gen.println();
        gen.println(varName + " = v;");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeAny type)
    {
        visitBasic(type);
    }
}
