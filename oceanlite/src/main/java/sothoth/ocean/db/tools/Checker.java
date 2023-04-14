package sothoth.ocean.db.tools;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;

import sothoth.ocean.db.pagefile.DbLogger;
import sothoth.ocean.db.pagefile.HashFile;

public final class Checker
{
    public static void main(String[] args) throws Exception
    {
        if (args.length != 1)
        {
            System.out.println("usage: java -cp ocean.jar ocean.db.tools.Checker path");
            System.exit(-1);
        }

        try
        {
            File pathFile = new File(args[0]);
            if (!pathFile.exists())
            {
                System.out.println(pathFile.getCanonicalPath() + " not exist");
                System.exit(-2);
            }

            final ArrayList<String> files2Check = new ArrayList<>();
            final ArrayList<String> logFiles2Check = new ArrayList<>();
            if (pathFile.isFile())
            {
                if (pathFile.getPath().endsWith(".odata"))
                {
                    files2Check.add(pathFile.getAbsolutePath());
                }
                else if (pathFile.getPath().endsWith(".olog"))
                {
                    logFiles2Check.add(pathFile.getAbsolutePath());
                }
            }
            else
            {
                File[] files = pathFile.listFiles();

                Arrays.sort(files, new Comparator<File>()
                {
                    @Override
                    public int compare(File file, File newFile)
                    {
                        if (file.lastModified() < newFile.lastModified())
                        {
                            return -1;
                        }
                        else if (file.lastModified() == newFile.lastModified())
                        {
                            return 0;
                        }
                        else
                        {
                            return 1;
                        }
                    }
                });

                for (File file : files)
                {
                    if (file.getPath().endsWith(".odata"))
                    {
                        files2Check.add(file.getAbsolutePath());
                    }
                    else if (file.getPath().endsWith(".olog"))
                    {
                        logFiles2Check.add(file.getAbsolutePath());
                    }
                }
            }

            for (String path : files2Check)
            {
                System.out.println("check " + path + " begin");
                if (!new HashFile(path).check())
                {
                    System.out.println("check " + path + " error\n");
                    System.exit(1);
                }
                else
                {
                    System.out.println("check " + path + " success\n");
                }
            }

            for (String path : logFiles2Check)
            {
                System.out.println("check " + path + " begin");
                if (!DbLogger.checkFile(new File(path)))
                {
                    System.out.println("check " + path + " error\n");
                    System.exit(2);
                }
                else
                {
                    System.out.println("check " + path + " success\n");
                }
            }

            System.out.println("all ok");
        }
        catch (Exception e)
        {
            e.printStackTrace();
            System.exit(-3);
        }
    }
}
