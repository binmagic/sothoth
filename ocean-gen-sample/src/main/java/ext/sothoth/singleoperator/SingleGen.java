package ext.sothoth.singleoperator;


import oceangen.Main;

public class SingleGen
{
    public static void main(String[] args) throws Exception
    {
        String xmlPath = SingleGen.class.getClassLoader().getResource("single.xml").getFile();
        String oupPath = SingleGen.class.getClassLoader().getResource("").getPath() + "/ext/sothoth/gen";
        Main.main(new String[] {xmlPath, oupPath, oupPath});
    }
}
