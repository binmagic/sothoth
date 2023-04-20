package oceangen.visitor;

import oceangen.types.Type;

import java.io.PrintStream;
import java.util.List;

public class BoxingDefine extends Define
{
    public BoxingDefine(String prefix, String varName, List<String> args, PrintStream ps)
    {
        super(prefix, varName, args, ps);
    }

    public BoxingDefine(String prefix, String varName, List<String> args, boolean log, PrintStream ps)
    {
        super(prefix, varName, args, log, ps);
    }

    public BoxingDefine(String prefix, String varName, PrintStream ps)
    {
        super(prefix, varName, ps);
    }

    public BoxingDefine(String prefix, String varName, String initValue, PrintStream ps)
    {
        super(prefix, varName, initValue, ps);
    }

    @Override
    protected String getTypeName(Type type)
    {
        return BoxingName.get(type);
    }
}
