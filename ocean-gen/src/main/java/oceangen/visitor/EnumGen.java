package oceangen.visitor;

import java.io.PrintStream;
import java.util.Map;

public class EnumGen extends oceangen.Generator
{
    private oceangen.types.TypeEnum e;

    public EnumGen(PrintStream ps, oceangen.types.TypeEnum e)
    {
        super(ps);
        this.e = e;
    }

    @Override
    public void gen(String packageParent)
    {
        String packageName = this.e.getPackageName();
        if (packageParent != null && !"".equals(packageParent))
        {
            packageName = packageParent + "." + packageName;
        }
        if (packageName != null)
        {
            println("package " + this.e.getPackageName() + ";");
            println();
        }
        println("public final class " + this.e.getSimpleClassName());
        println('{');
        addIndent();
        genDefine();
        reduceIndent();
        println('}');
    }

    private void genDefine()
    {
        for (Map.Entry<String, String> entry : this.e.getAllCases().entrySet())
        {
            this.e.getValueType().accept(new Define(indent() + "public final static ", entry.getKey(), entry.getValue(), this.ps));
        }
    }

}
