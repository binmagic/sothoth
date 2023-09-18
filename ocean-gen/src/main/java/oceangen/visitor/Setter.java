package oceangen.visitor;

import oceangen.Generator;
import oceangen.Utils;
import oceangen.types.Type;
import oceangen.types.TypeAny;

import java.util.HashMap;

public final class Setter extends AbstractSetter
{
    private  String beanName;

    @Deprecated
    public Setter(String varName, Generator gen)
    {
        super(varName, gen);
    }

    public Setter(String varName, String beanName, Generator gen)
    {
        super(varName, gen);
        this.beanName = beanName;
    }

    @Override
    protected void visitBasic(Type type)
    {
        String funName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        HashMap<String, Object> beanMetaData = new HashMap<>();
        beanMetaData.put("varName", varName);
        beanMetaData.put("boxingName", BoxingName.get(type));
        beanMetaData.put("funName", funName);
        beanMetaData.put("typeName", TypeName.get(type));
        beanMetaData.put("beanName", beanName);

        gen.print(Utils.getStringFromFreemarker("setter.ftl", beanMetaData));
    }

    @Override
    public void visit(TypeAny type)
    {
        visitBasic(type);
    }
}
