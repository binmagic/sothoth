package sothoth.ocean.base;

import meta.common.util.concurrent.ConcurrentHashSet;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import sothoth.ocean.tablemodel.Table;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

public final class Utils
{
    public static final int DEFAULT_CONCURRENCY_LEVEL = 1024;

    public static final Random RANDOM = new Random();

    public static void assertTrue(boolean result)
    {
        if (!result)
        {
            throw new RuntimeException("[ocean]assert failed");
        }
    }

    public static <K, V> ConcurrentHashMap<K, V> newConcurrentHashMap()
    {
        return new ConcurrentHashMap<K, V>(16, 0.75f, DEFAULT_CONCURRENCY_LEVEL);
    }

    public static <E> ConcurrentHashSet<E> newConcurrentHashSet()
    {
        return new ConcurrentHashSet<>(DEFAULT_CONCURRENCY_LEVEL);
    }

    public static int getIntValue(Element element, String attrName, int defaultValue)
    {
        String attrValue = element.getAttribute(attrName).trim();
        if (attrValue.isEmpty())
        {
            return defaultValue;
        }

        return Integer.parseInt(attrValue);
    }

    public static String normalizeDir(String dir)
    {
        dir = dir.trim().replace('\\', '/');
        if (!dir.endsWith("/"))
        {
            dir += "/";
        }
        return dir;
    }

    public static boolean copyFile(File srcFile, File destDir, String newFileName, boolean deleteExisting)
    {
        if (!srcFile.exists() || !destDir.exists() || newFileName == null)
        {
            return false;
        }

        try
        {
            File dstFile = new File(destDir, newFileName);
            if (srcFile.equals(dstFile))
            {
                return false;
            }

            if (deleteExisting && dstFile.exists() && !dstFile.delete())
            {
                return false;
            }

            Files.copy(srcFile.toPath(), dstFile.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
            return true;
        }
        catch (FileNotFoundException e)
        {
            e.printStackTrace();
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }

        return false;
    }

    public static Map<String, Integer> parseLockOrder(String lockOrderPath) throws Exception
    {
        File file = new File(lockOrderPath);
        final Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        final Element root = doc.getDocumentElement();
        final NodeList childrenNodes = root.getChildNodes();

        int nextId = 0;
        Map<String, Integer> name2order = new HashMap<>();

        for (int i = 0, length = childrenNodes.getLength(); i < length; ++i)
        {
            Node node = childrenNodes.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            if (!"lock".equalsIgnoreCase(node.getNodeName()))
            {
                continue;
            }

            Element element = (Element)node;
            if (name2order.put(element.getAttribute("name").toLowerCase(), nextId++) != null)
            {
                throw new RuntimeException("duplicated lock in lock order file");
            }
        }

        return name2order;
    }

    /**
     * 只针对FileTable mongodbTable id
     *
     * @param id table key id
     * @return database id
     * @see Table#nextKey()
     */
    public static int getDatabaseId(final long id)
    {
        return (int)(id & 0xFFF);
    }

    @SuppressWarnings("checkstyle:MethodTypeParameterName")
    public static <K1, K2> String combineKeys(K1 k1, K2 k2)
    {
        return k1.toString() + "-" + k2.toString();
    }

}
