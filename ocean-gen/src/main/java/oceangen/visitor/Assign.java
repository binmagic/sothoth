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

public class Assign implements Visitor
{
    private final String srcVarName;
    private final String dstVarName;
    private final String fieldName;
    private final String extra;
    private final Generator gen;

    public Assign(String srcVarName, String dstVarName, String fieldName, String extra, Generator gen)
    {
        this.srcVarName = srcVarName;
        this.dstVarName = dstVarName;
        this.fieldName = fieldName.contains("this.") ? fieldName.substring(5) : fieldName;
        this.extra = extra;
        this.gen = gen;
    }

    @Override
    public void visit(TypeByte type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeShort type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeInt type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeLong type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeFloat type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeBool type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeString type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeOctets type)
    {
        if (dstVarName != null)
        {
            gen.printfln("%s = %s.copy();", dstVarName, srcVarName);
        }
        else
        {
            gen.printf("%s.copy()", srcVarName);
        }
    }

    @Override
    public void visit(TypeList type)
    {
        gen.printfln("for (int i = 0; i < %s.size(); i++)", srcVarName);
        gen.println("{");
        gen.addIndent();
        gen.print(gen.indent() + dstVarName + ".add(");
        type.getValueType().accept(new Assign(srcVarName + ".get(i)", null, dstVarName, "i", gen));
        gen.print(");" + System.lineSeparator());
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeSet type)
    {
        gen.printfln("for (%s v : %s)", BoxingName.get(type.getValueType()), srcVarName);
        gen.println("{");
        gen.addIndent();
        gen.print(gen.indent() + dstVarName + ".add(");
        type.getValueType().accept(new Assign("v", null, dstVarName, "null", gen));
        gen.print(");" + System.lineSeparator());
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(TypeMap type)
    {
        Type keyType = type.getKeyType();
        Type valueType = type.getValueType();

        gen.printfln("for (java.util.Map.Entry<%s, %s> entry : %s.entrySet())", BoxingName.get(keyType), BoxingName.get(valueType), srcVarName);
        gen.println("{");
        gen.addIndent();
        gen.print(gen.indent() + dstVarName);
        gen.print(".put(");
        keyType.accept(new Assign("entry.getKey()", null, dstVarName, "null", gen));
        gen.print(", ");
        valueType.accept(new Assign("entry.getValue()", null, dstVarName, "entry.getKey()", gen));
        gen.print(");" + System.lineSeparator());
        gen.reduceIndent();
        gen.println("}");
    }

    @Override
    public void visit(Bean type)
    {
        if (dstVarName != null)
        {
            gen.printfln("%s = new %s(%s, this, \"%s\", %s);", dstVarName, type.getName(), srcVarName, fieldName, extra);
        }
        else
        {
            gen.printf("new %s(%s, this, \"%s\", %s)", type.getName(), srcVarName, fieldName, extra);
        }
    }

    @Override
    public void visit(TypeEnum type)
    {
    }

    @Override
    public void visit(TypeAny type)
    {
        if (dstVarName != null)
        {
            gen.printfln("%s = %s;", dstVarName, srcVarName);
        }
        else
        {
            gen.printf("%s", srcVarName);
        }
    }

    private void visitBasic(Type type)
    {
        if (dstVarName != null)
        {
            gen.printfln("%s = %s;", dstVarName, srcVarName);
        }
        else
        {
            gen.printf("%s", srcVarName);
        }
    }

}
