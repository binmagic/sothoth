package oceangen;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class SimpleGenerator extends Generator
{
    private final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

    public SimpleGenerator()
    {
        super(null);
        this.ps = new PrintStream(outputStream);
    }

    @Override
    public void gen(String packageParent)
    {

    }

    public String genCode()
    {
        return outputStream.toString();
    }

    public void reset()
    {
        outputStream.reset();
    }

}
