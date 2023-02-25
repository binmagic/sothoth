import oceangen.Main;
import org.junit.Assert;
import org.junit.Test;

import java.io.File;

/**
 * 通过解析ocean.xml生成Ocean表的范例
 */
public class GenerateOceanTableTest
{
    @Test
    public void testGenerateOceanTable() throws Exception
    {
        // 定义Ocean表——包括Ocean Bean——的XML文件，一般来说是手写的
        String oceanXmlPath = "src\\test\\resources\\ocean.xml";
        // 指明Ocean生成的java代码保存到哪里
        String javaCodePath = "generate\\src\\java";
        // 指明ocean.meta.xml文件生成到哪里，这是经过规范化的ocean元数据描述文件
        String dbMetaXmlPath = "generate\\";
        // 表示按照lite模式生成Ocean表
        String liteMark = "-lite";
        // 表示不生成数据同步协议的解析代码
        String skipSyncMark = "-skipSync";

        String[] args = new String[] {oceanXmlPath, javaCodePath, dbMetaXmlPath, liteMark, skipSyncMark};
        Main.main(args);

        Assert.assertTrue(new File("generate\\ocean.meta.xml").exists());
    }
}
