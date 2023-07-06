package oceangen;

import freemarker.template.Template;

import java.io.StringWriter;
import java.util.List;
import java.util.Map;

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
        return !("null".equalsIgnoreCase(name) || name.startsWith("_") && name.endsWith("_"));
    }

    public static String getStringFromFreemarker(String templateFileName, Map<String, Object> metaData)
    {
        StringWriter stringWriter = new StringWriter();
        try
        {
            Template template = OceanGenManager.getInstance().cfg.getTemplate(templateFileName);
            template.process(metaData, stringWriter);
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
        return stringWriter.toString();
    }

    public static List<String> splitGenCode(String code)
    {
        return List.of(code.split(System.lineSeparator()));
    }

    public static String deleteLineSeparatorGenCode(String code)
    {
        return code.replace(System.lineSeparator(), "");
    }

    public static String makeStrStartWithLowerCase(String str)
    {
        return Character.toLowerCase(str.charAt(0)) + str.substring(1);
    }
}
