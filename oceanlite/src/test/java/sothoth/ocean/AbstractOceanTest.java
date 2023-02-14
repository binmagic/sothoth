package sothoth.ocean;

import meta.common.util.concurrent.NameThreadFactory;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.yaml.snakeyaml.Yaml;
import sothoth.concurrent.AsyncActuator;
import sothoth.ocean.base.Conf;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

class AbstractOceanTest
{
    private static final int PROCEDURE_SIZE = 200;

    /**
     * 读取配置文件，初始化Ocean模块，为后续的测试做准备
     */
    @BeforeClass
    public static void classInit()
    {
        if (!Ocean.getInstance().isInitFinish())
        {
            oceanInit("config.yaml");
        }
    }

    private static void oceanInit(String configFile)
    {
        Conf config = null;
        try (InputStream is = new FileInputStream(configFile))
        {
            Yaml yaml = new Yaml();
            config = yaml.loadAs(is, Conf.class);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            Assert.fail(e.getMessage());
        }

        int threadNum = config.getThreadNum();
        ExecutorService executor = Executors.newFixedThreadPool(threadNum, new NameThreadFactory("Ocean-Task-"));
        AsyncActuator asyncActuator = new AsyncActuator();
        int slowQueueNum = threadNum - 2;
        if (slowQueueNum <= 0)
        {
            slowQueueNum = 1;
        }
        asyncActuator.init(PROCEDURE_SIZE, slowQueueNum, executor);

        threadNum = Math.max(3, threadNum / 10);
        ScheduledExecutorService scheduleExecutor = Executors.newScheduledThreadPool(threadNum, new NameThreadFactory("Ocean-Schedule-"));

        try
        {
            Ocean ocean = Ocean.getInstance();
            ocean.setSerializedExecutor(asyncActuator);
            ocean.setScheduleExecutor(scheduleExecutor);
            ocean.init(config);
            ocean.start();
        }
        catch (Exception e)
        {
            e.printStackTrace();
            Assert.fail(e.getMessage());
        }
    }

    @AfterClass
    public static void shutdown()
    {
        try
        {
            Ocean.getInstance().stop();
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }
}
