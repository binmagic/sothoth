package oceangen;

import java.util.stream.Stream;

public final class Main
{
    /**
     * 启动参数说明： 0 - ocean.xml的文件路径; 1 - 生成的代码保存到哪里; 2 - 生成的ocean.meta.xml文件保存到哪里 后续可以追加-lite和-memory
     *
     * @param args 启动参数
     */
    public static void main(String[] args) throws Exception
    {
        if (args.length < 2 || args.length > 6)
        {
            usage();
        }

        final String oceanXmlPath = args[0];
        final String javaCodePath = args[1];
        final boolean isOceanLite = checkMark(args, "-lite");
        final boolean isOnlyMemory = checkMark(args, "-memory");
        final boolean isSkipSync = checkMark(args, "-skipSync");

        OceanGenManager genManager = OceanGenManager.getInstance();

        genManager.loadXml(oceanXmlPath, isOnlyMemory ? PersistChange.ALL_MEMORY : PersistChange.FILE_TO_MONGODB);
        genManager.prepare(false);
        System.out.println("parse xml finished");

        genManager.genCode(javaCodePath, isOceanLite, isOnlyMemory, false);
        if (!isSkipSync)
        {
            genManager.genDataSync(javaCodePath);
        }
        if (args.length > 2)
        {
            String dbMetaXmlPath = args[2];
            genManager.genDbMetaXml(dbMetaXmlPath);
        }

        System.out.println("all done");
    }

    private static boolean checkMark(String[] args, String mark)
    {
        return Stream.of(args).anyMatch(mark::equalsIgnoreCase);
    }

    private static void usage()
    {
        System.out.println("Usage: java -jar oceangen.jar ocean.xml src [server_dir] [-lite] [-memory]");
        Runtime.getRuntime().exit(1);
    }
}
