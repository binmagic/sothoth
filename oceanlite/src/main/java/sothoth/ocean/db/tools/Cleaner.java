package sothoth.ocean.db.tools;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import sothoth.common.Octets;
import sothoth.ocean.db.pagefile.HashFile;

public final class Cleaner
{
    public static void main(String[] args) throws Exception
    {
        if (args.length != 2)
        {
            System.out.println("usage: java -cp ocean.jar ocean.db.tools.Cleaner input output");
            System.exit(-1);
        }

        try
        {
            File pathFile = new File(args[0]);
            if (!pathFile.exists())
            {
                System.out.println(pathFile.getCanonicalPath() + " not exist");
                System.exit(-1);
            }

            File outFile = new File(args[1]);
            if (pathFile.isFile() && outFile.isDirectory())
            {
                System.out.println(outFile.getCanonicalPath() + " not a file");
                System.exit(-1);
            }

            if (pathFile.isFile() && outFile.exists())
            {
                System.out.println(outFile.getCanonicalPath() + " already exist");
                System.exit(-1);
            }

            if (pathFile.isDirectory() && !outFile.isDirectory())
            {
                System.out.println(outFile.getCanonicalPath() + " not a directory");
                System.exit(-1);
            }

            if (pathFile.equals(outFile))
            {
                System.out.println("intput and output are the same file");
                System.exit(-1);
            }

            if (pathFile.isDirectory() && !outFile.exists())
            {
                System.out.println(outFile.getCanonicalPath() + " not exist");
                System.exit(-1);
            }

            HashMap<String, String> files2Check = new HashMap<>();
            if (pathFile.isFile())
            {
                files2Check.put(pathFile.getAbsolutePath(), outFile.getAbsolutePath());
            }
            else
            {
                File[] files = pathFile.listFiles();
                for (File file : files)
                {
                    if (file.getPath().endsWith(".odata"))
                    {
                        File newFile = new File(outFile, file.getName());
                        if (newFile.exists())
                        {
                            System.out.println(newFile.getCanonicalPath() + " already exist");
                            System.exit(-1);
                        }

                        files2Check.put(file.getAbsolutePath(), newFile.getAbsolutePath());
                    }
                }
            }

            for (Map.Entry<String, String> entry : files2Check.entrySet())
            {
                System.out.println("clean " + entry.getKey() + " begin");
                HashFile outHashFile = new HashFile(entry.getValue());
                FileVisitor fileVisitor = new FileVisitor(outHashFile);
                new HashFile(entry.getKey()).traverse(fileVisitor);
                outHashFile.flush();
                outHashFile.close();
            }

            System.out.println("all ok");
        }
        catch (Exception e)
        {
            e.printStackTrace();
            System.exit(-3);
        }
    }

    private static final class FileVisitor implements HashFile.Visitor
    {
        private HashFile outputFile;
        private int count = 0;

        FileVisitor(HashFile outputFile)
        {
            this.outputFile = outputFile;
        }

        @Override
        public void visit(byte[] key, byte[] value) throws Exception
        {
            outputFile.put(new Octets(key, key.length), new Octets(value, value.length));
            if (count++ > 5000)
            {
                outputFile.flush();
                count = 0;
            }
        }
    }
}
