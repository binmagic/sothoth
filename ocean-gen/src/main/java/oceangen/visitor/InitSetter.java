package oceangen.visitor;

import oceangen.Generator;
import oceangen.types.Type;

public class InitSetter extends AbstractSetter
{
    public InitSetter(String varName, Generator gen)
    {
        super(varName, gen);
    }

    @Override
    protected void visitBasic(Type type)
    {
        String funName = "init" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.printfln("public void %s(%s v)", funName, TypeName.get(type));
        gen.println("{");
        gen.addIndent();
        gen.println("this." + varName + " = v;");
        gen.reduceIndent();
        gen.println("}");
    }
}
