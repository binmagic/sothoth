package sothoth.ocean;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.yaml.snakeyaml.Yaml;
import sothoth.ocean.base.Conf;
import sothoth.ocean.db.Mongodb;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbClusterOceanDb;
import sothoth.ocean.tablemodel.FileTable;
import sothoth.ocean.tablemodel.HotspotManger;
import sothoth.ocean.tablemodel.MongodbBeanTable;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.ocean.table.IntIntFileTable;
import sothoth.test.ocean.table.IntIntTable;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 测试热数据加载
 */
public class HotKeysTest extends AbstractOceanTest
{
    private Ocean ocean;
    private HotspotManger hotspotManger;

    @Before
    public void init()
    {
        this.ocean = Ocean.getInstance();
        this.hotspotManger = HotspotManger.getInstance();
    }

    @Test
    public void testFileTableFlushAndLoadHotKeys()
    {
        final List<Integer> hotKeys = Arrays.asList(1, 2, 3);
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                hotKeys.forEach(key -> IntIntFileTable.put(key, 0));
                return true;
            }
        }.call();

        FileTable<?, ?> table = (FileTable<?, ?>)IntIntFileTable.getTable();
        table.flushHotKeys();
        table.loadHotKeys();

    }

    @Test
    public void testMongodbTableFlushAndLoadHotKeys() throws Exception
    {
        List<String> accounts = Arrays.asList("aa", "bb", "cc", "dd");
        accounts.parallelStream().forEach(AccountMongodbTable::getNoLock);
        String tableName = AccountMongodbTable.getTable().getName();

        ((MongodbBeanTable<?, ?>)AccountMongodbTable.getTable()).flushHotKeys();
        Mongodb mongodb = (Mongodb)Ocean.getInstance().getOceanDb();
        Set<?> hotKeys = mongodb.loadHotKeysV1(tableName);

        Assert.assertTrue(hotKeys.containsAll(accounts));

    }

    @Test
    public void hotKeyBenchmarkTestPutData() throws InterruptedException
    {
        int maxCount = 1_000;
        List<Integer> keys = new ArrayList<>(maxCount);
        for (int i = 0; i < maxCount; i++)
        {
            keys.add(i);
        }
        long t1 = System.currentTimeMillis();
        keys.parallelStream().forEach(i -> {
            //            if ((i & 1) == 1)
            //            {
            //                return;
            //            }
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    IntIntFileTable.put(i, i - 10);
                    Thread.sleep(new Random().nextInt(100));
                    return true;
                }
            }.call();
        });
        Thread.sleep(2000);
        System.out.printf("put data done, use %d secs\n", (System.currentTimeMillis() - t1) / 1000);

    }

    @Test
    public void hotKeyBenchmarkTestPutGetData()
    {
        int maxCount = 10_000_000;
        List<Integer> keys = new ArrayList<>(maxCount);
        Random random = new Random();
        for (int i = 0; i < maxCount; i++)
        {
            keys.add(random.nextInt(1_000_000));
        }
        long t1 = System.currentTimeMillis();
        ExecutorService executorService = Executors.newFixedThreadPool(200);
        keys.forEach(i -> {
            executorService.submit(new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    Integer data = IntIntFileTable.get(i);
                    if (data != null)
                    {
                        if (!i.equals(data))
                        {
                            System.out.printf("data %d error %d\n", i, data);
                        }
                    }
                    return true;
                }
            });
        });
        executorService.shutdown();
        try
        {
            if (executorService.awaitTermination(300, TimeUnit.SECONDS))
            {
                System.out.printf("**********get %d data, use %d ms\n", maxCount, System.currentTimeMillis() - t1);
            }
            else
            {
                System.out.print("**********time too long\n");
            }
        }
        catch (InterruptedException e)
        {
            throw new RuntimeException(e);
        }

    }

    @Test
    public void testThreadPool()
    {
        this.ocean.getSerializedExecutor().addQueueTask(null, new Runnable()
        {
            @Override
            public void run()
            {
                int i = 0;
                if (i == 0)
                {
                    //                    throw new RuntimeException();
                }
            }
        });

        this.ocean.getSerializedExecutor().addQueueTask(null, new Runnable()
        {
            @Override
            public void run()
            {
                int i = 0;
                if (i == 0)
                {
                    throw new RuntimeException();
                }
            }
        });
    }

    @Test
    public void testTransactionLockException() throws Exception
    {
        Procedure p1 = new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(1);
                Thread.sleep(2000);
                return true;
            }
        };
        p1.submit();
        Thread.sleep(1000);

        Procedure p2 = new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(0);
                IntIntTable.get(1);
                return true;
            }
        };
        p2.submit();
    }

    @Test
    public void testHotspotCfg() throws Exception
    {
        Conf config = null;
        try (InputStream is = new FileInputStream("config.yaml"))
        {
            Yaml yaml = new Yaml();
            config = yaml.loadAs(is, Conf.class);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            Assert.fail(e.getMessage());
        }
        this.hotspotManger.init(config);
    }

}