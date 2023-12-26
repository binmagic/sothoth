package oceangen.visitor;

import oceangen.Generator;
import oceangen.types.Type;

public class IdSetter extends SetterWithoutTransaction
{
    public IdSetter(String varName, Generator gen)
    {
        super(varName, gen);
    }

    @Override
    protected void visitBasic(Type type)
    {
        super.visitBasic(type);
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        gen.printfln("public void init" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1) + "(Object v)");
        gen.println("{");
        gen.addIndent();
        gen.printfln("this.%s = (%s)v;", varName, TypeName.get(type));
        gen.reduceIndent();
        gen.println("}");
    }
}
