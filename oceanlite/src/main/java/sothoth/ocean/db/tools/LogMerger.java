package sothoth.ocean.db.tools;

import java.io.File;

import sothoth.ocean.db.pagefile.DbLogger;

public class LogMerger
{
    public static void main(String[] args)
    {
        if (args.length != 2)
        {
            System.out.println("usage: java -cp ocean.jar ocean.db.tools.LogMerger inputFile outputFile");
            System.exit(-1);
        }

        try
        {
            File inputFile = new File(args[0]);
            if (!inputFile.exists())
            {
                System.out.println(inputFile.getCanonicalPath() + " not exist");
                System.exit(-2);
            }

            if (!inputFile.isFile())
            {
                System.out.println(inputFile.getCanonicalPath() + " not a file");
                System.exit(-3);
            }

            File outputFile = new File(args[1]);
            if (outputFile.exists() && !outputFile.isFile())
            {
                System.out.println(outputFile.getCanonicalPath() + " not a file");
                System.exit(-3);
            }

            DbLogger.mergeLog(inputFile, outputFile);
            System.out.println("merge success");
        }
        catch (Exception e)
        {
            e.printStackTrace();
            System.exit(-100);
        }
    }
}
