package oceangen;

import java.io.PrintStream;

public abstract class Generator
{
    private StringBuilder indent = new StringBuilder();
    protected PrintStream ps;

    public Generator(PrintStream ps)
    {
        this.ps = ps;
    }
    
    public final PrintStream getPrintStream()
    {
        return this.ps;
    }

    public String indent()
    {
        return this.indent.toString();
    }

    public void addIndent()
    {
        this.indent.append("    ");
    }

    public void reduceIndent()
    {
        indent.delete(0, 4);
        //        this.indent.deleteCharAt(this.indent.length() - 1);
    }

    public void resetIndent()
    {
        this.indent = new StringBuilder();
    }

    public void print(char x)
    {
        this.ps.print(x);
    }

    public void print(String str)
    {
        this.ps.print(str);
    }

    public void println()
    {
        this.ps.println();
    }

    public void println(char x)
    {
        this.ps.print(indent());
        this.ps.println(x);
    }

    public void println(String str)
    {
        this.ps.println(indent() + str);
    }

    public void printf(String format, Object... args)
    {
        this.ps.printf(format, args);
    }

    public void printfln(String format, Object... args)
    {
        this.ps.printf(indent() + format, args);
        this.ps.println();
    }

    public abstract void gen(String packageParent);
}
