package oceangen;

public final class Main
{
    /**
     * 启动参数说明： 0 - ocean.xml的文件路径; 1 - 生成的代码保存到哪里; 2 - 生成的ocean.meta.xml文件保存到哪里 后续可以追加-lite和-memory
     *
     * @param args 启动参数
     */
    public static void main(String[] args) throws Exception
    {
        if (args.length < 2 || args.length > 5)
        {
            usage();
        }

        final String oceanXmlPath = args[0];
        final String javaCodePath = args[1];
        final boolean isOceanLite = checkMark(args, "-lite");
        boolean isOnlyMemory = checkMark(args, "-memory");

        OceanGenManager.getInstance().loadXml(oceanXmlPath, isOnlyMemory ? PersistChange.ALL_MEMORY : PersistChange.FILE_TO_MONGODB);
        OceanGenManager.getInstance().prepare();
        System.out.println("parse xml finished");

        OceanGenManager.getInstance().genCode(javaCodePath, isOceanLite, isOnlyMemory);
        OceanGenManager.getInstance().genDataSync(javaCodePath);
        if (args.length > 2)
        {
            String dbMetaXmlPath = args[2];
            OceanGenManager.getInstance().genDbMetaXml(dbMetaXmlPath);
        }

        System.out.println("all done");
    }

    private static boolean checkMark(String[] args, String mark)
    {
        boolean isMark = false;
        for (String arg : args)
        {
            if (arg.equalsIgnoreCase(mark))
            {
                isMark = true;
                break;
            }
        }
        return isMark;
    }

    private static void usage()
    {
        System.out.println("Usage: java -jar oceangen.jar ocean.xml src [server_dir] [-lite] [-memory]");
        Runtime.getRuntime().exit(1);
    }
}
