package oceangen;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class SimpleGenerator extends Generator
{
    private ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    private PrintStream printStream = new PrintStream(outputStream);

    SimpleGenerator()
    {
        super(null);
        this.ps = printStream;
    }

    @Override
    public void gen(String packageParent)
    {

    }

    public String genCode()
    {
        return outputStream.toString();
    }

}
