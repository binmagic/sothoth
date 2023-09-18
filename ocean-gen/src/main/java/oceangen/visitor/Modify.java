package oceangen.visitor;

import oceangen.Generator;
import oceangen.SimpleGenerator;
import oceangen.Utils;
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

import java.util.HashMap;
import java.util.List;

public final class Modify implements Visitor
{
    private String varName;
    private Generator gen;

    public Modify(String varName, Generator generator)
    {
        this.varName = varName;
        this.gen = generator;
    }

    @Override
    public void visit(TypeInt type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popInt());");
    }

    @Override
    public void visit(TypeFloat type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popFloat());");
    }

    @Override
    public void visit(TypeBool type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popBoolean());");
    }

    @Override
    public void visit(TypeString type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popString());");
    }

    @Override
    public void visit(TypeOctets type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popOctets());");
    }

    @Override
    public void visit(TypeList type)
    {
        Type valueType = type.getValueType();
        HashMap<String, Object> beanMetaData = new HashMap<>();
        SimpleGenerator simpleGenerator = new SimpleGenerator();
        valueType.accept(new Define("", "v", (List<String>)null, simpleGenerator.getPrintStream()));
        beanMetaData.put("defineValue", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        simpleGenerator.reset();
        valueType.accept(new Unmarshal("v", simpleGenerator));
        beanMetaData.put("unmarshalValue", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        beanMetaData.put("varName", "this." + varName + "Proxy");

        if (valueType.isBasicType())
        {
            gen.print(Utils.getStringFromFreemarker("listBasicModify.ftl", beanMetaData));
        }
        else
        {
            gen.print(Utils.getStringFromFreemarker("listBeanModify.ftl", beanMetaData));
        }

    }

    @Override
    public void visit(TypeSet type)
    {
        Type valueType = type.getValueType();
        HashMap<String, Object> beanMetaData = new HashMap<>();
        SimpleGenerator simpleGenerator = new SimpleGenerator();
        valueType.accept(new Define("", "v", (List<String>)null, simpleGenerator.getPrintStream()));
        beanMetaData.put("defineValue", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        simpleGenerator.reset();
        valueType.accept(new Unmarshal("v", simpleGenerator));
        beanMetaData.put("unmarshalValue", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        String varProxy = "this." + varName + "Proxy";
        beanMetaData.put("varName", varProxy);
        beanMetaData.put("boxingName", BoxingName.get(type.getValueType()));

        if (valueType.isBasicType())
        {
            gen.print(Utils.getStringFromFreemarker("setBasicModify.ftl", beanMetaData));
        }
        else
        {
            gen.print(Utils.getStringFromFreemarker("setBeanModify.ftl", beanMetaData));
        }
    }

    @Override
    public void visit(TypeMap type)
    {
        HashMap<String, Object> beanMetaData = new HashMap<>();
        SimpleGenerator simpleGenerator = new SimpleGenerator();
        Type keyType = type.getKeyType();
        keyType.accept(new Define("", "k", (List<String>)null, simpleGenerator.getPrintStream()));
        beanMetaData.put("defineKey", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        simpleGenerator.reset();
        keyType.accept(new Unmarshal("k", simpleGenerator));
        beanMetaData.put("unmarshalKey", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        simpleGenerator.reset();

        Type valueType = type.getValueType();
        valueType.accept(new Define("", "v", (List<String>)null, simpleGenerator.getPrintStream()));
        beanMetaData.put("defineValue", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        simpleGenerator.reset();
        valueType.accept(new Unmarshal("v", simpleGenerator));
        beanMetaData.put("unmarshalValue", Utils.deleteLineSeparatorGenCode(simpleGenerator.genCode()));
        String varProxy = "this." + varName + "Proxy";

        beanMetaData.put("varName", varProxy);

        beanMetaData.put("keyBoxingName", BoxingName.get(keyType));
        beanMetaData.put("valueBoxingName", BoxingName.get(valueType));

        if (valueType.isBasicType())
        {
            gen.print(Utils.getStringFromFreemarker("mapBasicModify.ftl", beanMetaData));
        }
        else
        {
            gen.print(Utils.getStringFromFreemarker("mapBeanModify.ftl", beanMetaData));
        }
    }

    @Override
    public void visit(Bean type)
    {
        gen.println("this." + varName + ".modify(oc);");
    }

    @Override
    public void visit(TypeEnum type)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void visit(TypeByte type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popByte());");
    }

    @Override
    public void visit(TypeShort type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popShort());");
    }

    @Override
    public void visit(TypeLong type)
    {
        String setVarFunName = "set" + Character.toUpperCase(varName.charAt(0)) + varName.substring(1);
        gen.println(setVarFunName + "(oc.popLong());");
    }

    @Override
    public void visit(TypeAny type)
    {
        throw new UnsupportedOperationException();
    }
}
