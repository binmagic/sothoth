package oceangen.visitor;

import oceangen.Generator;
import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.TypeList;
import oceangen.types.TypeMap;
import oceangen.types.TypeSet;

public class SetterWithoutTransaction extends AbstractSetter
{
    public SetterWithoutTransaction(String varName, Generator gen)
    {
        super(varName, gen);
    }

    @Override
    public void visit(TypeList type)
    {
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.println(varName + ".clear();");
        gen.println(varName + ".addAll(v);");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeSet type)
    {
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.println(varName + ".clear();");
        gen.println(varName + ".addAll(v);");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeMap type)
    {
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.println(varName + ".clear();");
        gen.println(varName + ".putAll(v);");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(Bean type)
    {
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.println(varName + " = v;");
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    protected void visitBasic(Type type)
    {
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.println(varName + " = v;");
        gen.reduceIndent();
        gen.println("}");
    }
}
