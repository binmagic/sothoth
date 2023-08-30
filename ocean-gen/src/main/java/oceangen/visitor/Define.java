package oceangen.visitor;

import oceangen.OceanGenManager;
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

import java.io.PrintStream;
import java.util.List;

public class Define implements Visitor
{
    private String prefix;
    private String varName;
    private String initValue;
    private List<String> args;
    private boolean log = false;
    private PrintStream ps;

    public Define(String prefix, String varName, List<String> args, PrintStream ps)
    {
        this.prefix = prefix;
        this.varName = varName;
        this.args = args;
        this.ps = ps;
    }

    public Define(String prefix, String varName, List<String> args, boolean log, PrintStream ps)
    {
        this.prefix = prefix;
        this.varName = varName;
        this.args = args;
        this.log = log;
        this.ps = ps;
    }

    public Define(String prefix, String varName, PrintStream ps)
    {
        this.prefix = prefix;
        this.varName = varName;
        this.ps = ps;
    }

    public Define(String prefix, String varName, String initValue, PrintStream ps)
    {
        this.prefix = prefix;
        this.varName = varName;
        this.initValue = initValue;
        this.ps = ps;
    }

    @Override
    public void visit(TypeInt type)
    {
        defineBasic(type);
    }

    @Override
    public void visit(TypeFloat type)
    {
        defineBasic(type);
    }

    @Override
    public void visit(TypeBool type)
    {
        defineBasic(type);
    }

    @Override
    public void visit(TypeString type)
    {
        StringBuilder sb = new StringBuilder();
        tryAddBsonProperty(sb);
        sb.append(this.prefix + TypeName.get(type) + " " + this.varName);
        if (this.initValue != null)
        {
            sb.append(" = \"").append(this.initValue).append("\"");
        }
        else
        {
            sb.append(" = \"\"");
        }
        sb.append(";");
        ps.println(sb);
    }

    @Override
    public void visit(TypeOctets type)
    {
        String packageParent = OceanGenManager.getInstance().getPackageParent();
        if (null == packageParent || packageParent.isEmpty())
        {
            ps.println(this.prefix + "common.Octets " + this.varName + " = new common.Octets();");
        }
        else
        {
            ps.println(this.prefix + "meta.common.io.Octets " + this.varName + " = new meta.common.io.Octets();");
        }
    }

    @Override
    public void visit(TypeList type)
    {
        String typeName = TypeName.get(type);
        String valueBoxingName = BoxingName.get(type.getValueType());
        ps.println(String.format("%sjava.util.List<%s> %s = new %s();", this.prefix, valueBoxingName, this.varName, typeName));
        if (log)
        {
            ps.println(String.format("%sjava.util.List<%s> %sProxy = new sothoth.ocean.transaction.log.LogList<>(new Field(this, \"%s\"), %3$s);", this.prefix,
                    valueBoxingName, this.varName, varName));
        }
    }

    @Override
    public void visit(TypeSet type)
    {
        String typeName = TypeName.get(type);
        String valueBoxingName = BoxingName.get(type.getValueType());
        ps.println(String.format("%sjava.util.Set<%s> %s = new %s();", this.prefix, valueBoxingName, this.varName, typeName));

        if (log)
        {
            ps.println(String.format("%sjava.util.Set<%s> %sProxy = new sothoth.ocean.transaction.log.LogSet<>(new Field(this, \"%s\"), %3$s);", this.prefix,
                    valueBoxingName, this.varName, varName));
        }
    }

    @Override
    public void visit(TypeMap type)
    {
        String typeName = TypeName.get(type);
        String keyBoxingName = BoxingName.get(type.getKeyType());
        String valueBoxingName = BoxingName.get(type.getValueType());
        ps.println(String.format("%sjava.util.Map<%s, %s> %s = new %s();", this.prefix, keyBoxingName, valueBoxingName, this.varName, typeName));
        if (log)
        {
            ps.println(
                    String.format("%sjava.util.Map<%s, %s> %sProxy = new sothoth.ocean.transaction.log.LogMap<>(new Field(this, \"%4$s\"), %4$s);", this.prefix,
                            keyBoxingName, valueBoxingName, this.varName));
        }
    }

    @Override
    public void visit(Bean type)
    {
        if (args == null)
        {
            defineNoBasic(type);
        }
        else
        {
            String typeName = TypeName.get(type);
            ps.println(String.format("%s%s %s = new %s(%s, %s, %s);", this.prefix, typeName, this.varName, typeName, args.get(0), args.get(1), args.get(2)));
        }
    }

    @Override
    public void visit(TypeEnum type)
    {
        defineBasic(type.getValueType());
    }

    @Override
    public void visit(TypeByte type)
    {
        defineBasic(type);
    }

    @Override
    public void visit(TypeShort type)
    {
        defineBasic(type);
    }

    @Override
    public void visit(TypeLong type)
    {
        defineBasic(type);
    }

    @Override
    public void visit(TypeAny type)
    {
        StringBuilder sb = new StringBuilder();
        sb.append(this.prefix + TypeName.get(type) + " " + this.varName);
        if (this.initValue != null)
        {
            sb.append(" = ").append(this.initValue);
        }
        sb.append(";");
        ps.println(sb);
    }

    private void defineBasic(Type type)
    {
        StringBuilder sb = new StringBuilder();
        tryAddBsonProperty(sb);
        sb.append(this.prefix + getTypeName(type) + " " + this.varName);
        if (this.initValue != null)
        {
            sb.append(" = ").append(this.initValue);
        }
        sb.append(";");
        ps.println(sb);
    }

    private void tryAddBsonProperty(StringBuilder sb)
    {
        if (this.varName.equals("tableKey__"))
        {
            sb.append("@org.bson.codecs.pojo.annotations.BsonProperty(\"").append("_id").append("\")").append(System.lineSeparator());
        }
        if (this.varName.equalsIgnoreCase("id"))
        {
            sb.append("@org.bson.codecs.pojo.annotations.BsonProperty(\"").append(this.varName).append("\")").append(System.lineSeparator());
        }
    }

    private void defineNoBasic(Type type)
    {
        String typeName = TypeName.get(type);
        ps.println(this.prefix + typeName + " " + this.varName + " = new " + typeName + "();");
    }

    protected String getTypeName(Type type)
    {
        return TypeName.get(type);
    }
}
