package oceangen;

public final class Utils
{
    public static String getSimpleName(String fullName)
    {
        int index = fullName.lastIndexOf('.');
        return fullName.substring(index + 1);
    }

    public static String getPackageName(String fullName)
    {
        int index = fullName.lastIndexOf('.');
        return index < 0 ? null : fullName.substring(0, index);
    }

    public static boolean isInSamePackage(String name1, String name2)
    {
        return getPackageName(name1).equals(getPackageName(name2));
    }

    public static String normalizeDirName(String dirName)
    {
        return dirName.replace('\\', '/').endsWith("/") ? dirName : dirName + '/';
    }

    public static void logAndExit(String msg)
    {
        System.out.println(msg);
        System.exit(1);
    }

    public static void logAndExit(String format, Object... args)
    {
        System.out.println(String.format(format, args));
        System.exit(1);
    }

    public static boolean checkName(String name)
    {
        return !(name.equalsIgnoreCase("null") || name.startsWith("_") && name.endsWith("_"));
    }
}
