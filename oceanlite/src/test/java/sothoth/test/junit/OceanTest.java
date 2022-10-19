package sothoth.test.junit;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.yaml.snakeyaml.Yaml;
import sothoth.ocean.Ocean;
import sothoth.ocean.base.Conf;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

public abstract class OceanTest
{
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

    public static void oceanInit(String configFile)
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
        try
        {
            Ocean.getInstance().init(config);
            Ocean.getInstance().start();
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
        //        try
        //        {
        //            Ocean.getInstance().stop();
        //        }
        //        catch (Exception e)
        //        {
        //            throw new RuntimeException(e);
        //        }
    }
}
