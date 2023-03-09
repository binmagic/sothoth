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
        gen.println();
        gen.println("@Deprecated");
        gen.println("// This method does not support transactions, can not be rolled back, use with caution!");
        gen.printfln("public void initId(Object v)");
        gen.println("{");
        gen.addIndent();
        gen.printfln("%s = (%s)v;", varName, TypeName.get(type));
        gen.reduceIndent();
        gen.println("}");
    }
}
