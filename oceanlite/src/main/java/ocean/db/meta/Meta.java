package ocean.db.meta;

import org.apache.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class Meta
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    Map<String, Bean> beans = new HashMap<>();
    Map<String, MetaTable> tables = new HashMap<>();

    public Meta(String filePath) throws Exception
    {
        loadMetaXml(filePath);
    }

    public Map<String, MetaTable> getTables()
    {
        return tables;
    }

    public MetaTable getTable(String tableName)
    {
        return tables.get(tableName);
    }

    public boolean checkNeedTransform(Meta newMeta)
    {
        boolean result = false;
        for (MetaTable table : tables.values())
        {
            if (!newMeta.tables.containsKey(table.getTableName()))
            {
                logger.info("delete table: " + table.getTableName());
            }
        }

        for (MetaTable table : newMeta.tables.values())
        {
            MetaTable old = tables.get(table.getTableName());
            if (old == null)
            {
                logger.info("add table: " + table.getTableName());
                continue;
            }

            if (!old.equals(table))
            {
                logger.info("table: " + old.getTableName() + " need transform");
                result = true;
            }
        }

        return result;
    }

    public boolean checkCompatible(Meta newMeta)
    {
        boolean result = true;
        for (MetaTable table : newMeta.tables.values())
        {
            MetaTable old = tables.get(table.getTableName());
            if (old == null)
            {
                continue;
            }

            if (!old.compatible(table))
            {
                result = false;
                logger.error("table: " + old.getTableName() + " can not transform automaticlly");
            }
        }

        return result;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (obj.getClass() != getClass())
        {
            return false;
        }

        Meta other = (Meta)obj;

        if (other.tables.size() != tables.size())
        {
            return false;
        }

        for (MetaTable table : tables.values())
        {
            MetaTable otherTable = other.tables.get(table.getTableName());
            if (otherTable == null)
            {
                return false;
            }

            if (!otherTable.equals(table))
            {
                return false;
            }
        }

        return true;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(beans, tables);
    }

    @SuppressWarnings("checkstyle:ReturnCount")
    Variable createVariable(String type, boolean createBean, String... extra)
    {
        if (type.equals("byte"))
        {
            return new ByteVariable();
        }
        if (type.equals("short"))
        {
            return new ShortVariable();
        }
        if (type.equals("int"))
        {
            return new IntVariable();
        }
        if (type.equals("long"))
        {
            return new LongVariable();
        }
        if (type.equals("float"))
        {
            return new FloatVariable();
        }
        if (type.equals("bool"))
        {
            return new BoolVariable();
        }
        if (type.equals("string"))
        {
            return new StringVariable();
        }
        if (type.equals("octets"))
        {
            return new OctetsVariable();
        }
        if (type.equals("set"))
        {
            return new SetVariable(createVariable(extra[1], createBean));
        }
        if (type.equals("list"))
        {
            return new ListVariable(createVariable(extra[1], createBean));
        }
        if (type.equals("map"))
        {
            return new MapVariable(createVariable(extra[0], createBean), createVariable(extra[1], createBean));
        }
        Bean bean = beans.get(type);
        if (bean == null)
        {
            throw new RuntimeException("unknown type:" + type);
        }
        return createBean ? bean.dupclicate() : bean;
    }

    private boolean loadMetaXml(String filePath) throws Exception
    {
        File file = new File(filePath);
        if (!file.exists())
        {
            return false;
        }

        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        Element root = doc.getDocumentElement();
        NodeList nodeList = root.getChildNodes();

        for (int i = 0; i < nodeList.getLength(); ++i)
        {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            Element element = (Element)node;
            if (element.getNodeName().equalsIgnoreCase("bean"))
            {
                if (element.hasAttribute("any"))
                {
                    continue;
                }

                Bean bean = new Bean(element.getAttribute("name"), this);
                if (beans.put(bean.getTypeName(), bean) != null)
                {
                    throw new RuntimeException("duplicated bean " + bean.getTypeName());
                }
            }
        }

        for (int i = 0; i < nodeList.getLength(); ++i)
        {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            Element element = (Element)node;
            if (element.getNodeName().equalsIgnoreCase("bean"))
            {
                if (element.hasAttribute("any"))
                {
                    continue;
                }

                Bean bean = beans.get(element.getAttribute("name"));
                bean.init(element);
            }
        }

        for (int i = 0; i < nodeList.getLength(); ++i)
        {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            Element element = (Element)node;
            if (element.getNodeName().equalsIgnoreCase("table"))
            {
                if (!element.getAttribute("persist").equals("file"))
                {
                    continue;
                }

                MetaTable table = new MetaTable(element, this);
                if (tables.put(table.getTableName(), table) != null)
                {
                    throw new RuntimeException("duplicated table " + table.getTableName());
                }
            }
        }

        return true;
    }

}
