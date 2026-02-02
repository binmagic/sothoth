package sothoth.ocean.partial.processor;

public class PathBuilder
{

    public static String buildPath(String path, String... field)
    {
        if (path == null || path.isEmpty())
        {
            return String.join(".", field);
        }
        return path + "." + String.join(".", field);
    }
}
