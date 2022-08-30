package sothoth.ocean.db.tools;

import sothoth.ocean.base.Conf;
import sothoth.ocean.db.OceanDb;
import org.yaml.snakeyaml.Yaml;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.pagefile.FileOceanDb;

import java.io.InputStream;

/**
 * 当元数据改变时，对数据库进行迁移的工具
 */
public final class Transform
{
    public static void main(String[] args) throws Exception
    {
        if (args.length != 2)
        {
            System.out.println("java -cp ocean.jar ocean.db.tools.Transform ocean.db.conf newDir");
            System.exit(1);
        }

        try
        {
            InputStream is = Conf.class.getClassLoader().getResourceAsStream(args[0]);
            Yaml yaml = new Yaml();
            Conf config = yaml.loadAs(is, Conf.class);
            FileOceanDb oceanDb = (FileOceanDb)OceanDb.getIns(OceanDbEnum.FILE);
            oceanDb.init(config);
            if (oceanDb.checkNeedTransform())
            {
                if (!oceanDb.transform(args[1]))
                {
                    System.exit(2);
                }
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
