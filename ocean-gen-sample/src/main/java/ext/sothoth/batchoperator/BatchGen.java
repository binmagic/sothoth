package ext.sothoth.batchoperator;


import oceangen.Main;

public class BatchGen
{
    public static void main(String[] args) throws Exception
    {
        String xmlPath = BatchGen.class.getClassLoader().getResource("batch.xml").getFile();
        String oupPath = BatchGen.class.getClassLoader().getResource("").getPath() + "ext/sothoth/gen";
        Main.main(new String[] {xmlPath, oupPath, oupPath});
    }
}
