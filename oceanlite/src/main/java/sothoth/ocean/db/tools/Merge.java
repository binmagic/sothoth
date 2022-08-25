package sothoth.ocean.db.tools;

import java.io.File;
import java.io.FileFilter;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;

import sothoth.common.Octets;
import sothoth.ocean.base.Utils;
import sothoth.ocean.db.pagefile.HashFile;
import sothoth.ocean.db.meta.Meta;
import sothoth.ocean.db.meta.MetaTable;

public final class Merge
{
    public static void main(String[] args) throws Exception
    {
        if (args.length != 2)
        {
            System.out.println("java -cp ocean.jar ocean.db.tools.Merge fullDBDir frontDBDir");
            System.exit(1);
        }

        try
        {
            File fullDir = new File(args[0]);
            if (!fullDir.exists() || !fullDir.isDirectory())
            {
                System.err.println("wrong fullDBDir: " + args[0]);
                System.exit(1);
            }

            File fullMetaFile = new File(fullDir, "_meta_");
            if (!fullMetaFile.exists() || !fullMetaFile.isFile())
            {
                System.err.println("no _meta_ file in fullDBDir: " + args[0]);
                System.exit(2);
            }

            File frontDir = new File(args[1]);
            if (!frontDir.exists() || !frontDir.isDirectory())
            {
                System.err.println("wrong frontDBDir: " + args[1]);
                System.exit(3);
            }

            File frontMetaFile = new File(frontDir, "_meta_");
            if (!frontMetaFile.exists() || !frontMetaFile.isFile())
            {
                System.err.println("no _meta_ file in frontDBDir: " + args[1]);
                System.exit(4);
            }

            Meta fullMeta = new Meta(fullMetaFile.getAbsolutePath());
            Meta frontMeta = new Meta(frontMetaFile.getAbsolutePath());

            File[] dataFiles = frontDir.listFiles(new FileFilter()
            {
                @Override
                public boolean accept(File pathname)
                {
                    return pathname.isFile() && pathname.getName().endsWith(".odata");
                }
            });

            ArrayList<File> files2Merge = new ArrayList<>();
            for (File dataFile : dataFiles)
            {
                String fileName = dataFile.getName();
                String tableName = fileName.substring(0, fileName.length() - ".odata".length());

                MetaTable frontTable = frontMeta.getTable(tableName);
                if (frontTable == null)
                {
                    System.out.println(String.format("ignore file %s", fileName));
                    continue;
                }

                files2Merge.add(dataFile);

                MetaTable fullTable = fullMeta.getTable(tableName);
                if (fullTable != null && !frontTable.equals(fullTable))
                {
                    System.err.println(String.format("table %s data format not the same", tableName));
                    System.exit(5);
                }
            }

            for (File dataFile : files2Merge)
            {
                String fileName = dataFile.getName();
                File fullDataFile = new File(fullDir, fileName);
                if (!fullDataFile.exists())
                {
                    System.out.println(String.format("begin copy [%s] to [%s]", dataFile.getAbsolutePath(), fullDataFile.getAbsolutePath()));
                    if (!Utils.copyFile(dataFile, fullDir, dataFile.getName(), false))
                    {
                        System.err.println(String.format("copy [%s] to [%s] error!", dataFile.getAbsolutePath(), fullDataFile.getAbsolutePath()));
                        System.exit(6);
                    }
                }
                else
                {
                    HashFile dataHashFile = new HashFile(dataFile.getAbsolutePath());
                    HashFile fullHashFile = new HashFile(fullDataFile.getAbsolutePath());

                    final long recordTotal = dataHashFile.getRecordNum();

                    System.out.println(
                            String.format("begin merge [%s] to [%s], recordTotal=%d", dataFile.getAbsolutePath(), fullDataFile.getAbsolutePath(), recordTotal));

                    final AtomicLong recordCount = new AtomicLong(0);
                    final Octets keyOc = new Octets();
                    final Octets valueOc = new Octets();
                    dataHashFile.traverse(new HashFile.Visitor()
                    {
                        @Override
                        public void visit(byte[] key, byte[] value) throws Exception
                        {
                            keyOc.set(key, 0, key.length);
                            valueOc.set(value, 0, value.length);

                            if (valueOc.size() > 0)
                            {
                                fullHashFile.put(keyOc, valueOc);
                            }
                            else
                            {
                                fullHashFile.remove(keyOc);
                            }

                            long count = recordCount.incrementAndGet();
                            if ((count % 10000L) == 0L)
                            {
                                fullHashFile.flush(false);
                                System.out.println(String.format("%d/%d", count, recordTotal));
                            }
                        }
                    });

                    fullHashFile.setNextKey(Math.max(fullHashFile.getNextKey(), dataHashFile.getNextKey()));
                    fullHashFile.flush();
                }
            }

            System.out.println("all finished");
        }
        catch (Exception e)
        {
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
