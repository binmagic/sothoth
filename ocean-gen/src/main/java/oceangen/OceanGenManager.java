package oceangen;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import oceangen.datasync.AdapterBase;
import oceangen.datasync.BatchOperate;
import oceangen.datasync.BatchOperator;
import oceangen.datasync.SingleOperate;
import oceangen.datasync.SingleOperator;
import oceangen.datasync.TableTypeEnum;
import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.TypeCollection;
import oceangen.types.TypeList;
import oceangen.types.TypeMap;
import oceangen.types.Variable;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public final class OceanGenManager
{
    private static final OceanGenManager INSTANCE = new OceanGenManager();
    private String packageParent;
    private String use;
    private Map<String, Table> tables = new HashMap<>();
    private Map<Integer, Table> id2table = new HashMap<>();
    private Map<String, Bean> beans = new HashMap<>();
    private boolean isOceanLite = false;
    private boolean isOnlyMemory = false;

    public static OceanGenManager getInstance()
    {
        return INSTANCE;
    }

    public Collection<Table> getTables()
    {
        return tables.values();
    }

    public Map<Integer, Table> getId2Tables()
    {
        return id2table;
    }

    public boolean isForOceanLite()
    {
        return isOceanLite;
    }

    public String getPackageParent()
    {
        return packageParent;
    }

    public void loadXml(String path, PersistChange persistChange) throws Exception
    {
        final int defaultCache = Integer.parseInt(System.getProperty("cache", "10000"));
        use = "";
        File xmlFile = new File(path);
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setIgnoringComments(true);
        Document doc = factory.newDocumentBuilder().parse(xmlFile);
        Element root = doc.getDocumentElement();
        NodeList nodeList = root.getChildNodes();
        for (int i = 0; i < nodeList.getLength(); ++i)
        {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            if ("table".equalsIgnoreCase(node.getNodeName()))
            {
                Element element = (Element)node;
                if ("client".equalsIgnoreCase(use))
                {
                    if (!element.hasAttribute("dataSyncType"))
                    {
                        continue;
                    }
                    String dataSyncType = element.getAttribute("dataSyncType");
                    if (!"1".equals(dataSyncType) && !"2".equals(dataSyncType))
                    {
                        continue;
                    }
                }

                Table table = new Table((Element)node, persistChange, defaultCache, use);
                if (this.tables.put(table.getName(), table) != null)
                {
                    throw new RuntimeException("duplicate table name : " + table.getName());
                }
                if (this.id2table.put(table.getId(), table) != null)
                {
                    throw new RuntimeException("duplicate table id : " + table.getId());
                }

            }
            else if ("bean".equalsIgnoreCase(node.getNodeName()))
            {
                Bean bean = new Bean((Element)node, use);
                if (this.tables.containsKey(bean.getName()) || this.beans.put(bean.getName(), bean) != null)
                {
                    throw new RuntimeException("duplicate bean name : " + bean.getName());
                }
            }
            else if ("import".equalsIgnoreCase(node.getNodeName()))
            {
                String importFile = ((Element)node).getAttribute("file");
                loadXml(importFile, persistChange);
            }
            else if ("package".equalsIgnoreCase(node.getNodeName()))
            {
                this.packageParent = ((Element)node).getAttribute("parent");
                System.out.println(packageParent);
            }
            else if ("dataSync".equalsIgnoreCase(node.getNodeName()))
            {
                this.use = ((Element)node).getAttribute("use");
                System.out.println(use);
            }
            else
            {
                throw new RuntimeException("unknown element : " + node.getNodeName());
            }
        }
    }

    public void prepare()
    {
        // 给Table直接操作的Bean加上id属性
        //        tables.values().forEach(table -> {
        //            String keyType = table.getRawKeyType();
        //            Bean bean = beans.get(table.getRawValueType());
        //            if (bean != null)
        //            {
        //                bean.getVariables().put("id", new Variable("id", keyType, true));
        //            }
        //        });
        //
        //        tables.values().stream().map(Table::getRawValueType).distinct().map(this.beans::get).filter(Objects::nonNull)
        //            .forEach(bean -> bean.getVariables().put("id", new Variable("id", "string", true)));

        for (Map.Entry<String, Table> entry : this.tables.entrySet())
        {
            try
            {
                entry.getValue().prepare();
            }
            catch (Exception e)
            {
                System.out.println("parse table " + entry.getKey() + " failed");
                e.printStackTrace();
            }
        }

        tables.values().forEach(table -> {
            String keyType = table.getKeyType().getName();
            Bean bean = beans.get(table.getRawValueType());
            if (bean != null)
            {
                bean.getVariables().put("id", new Variable("id", keyType, true));
            }
        });

        for (Map.Entry<String, Bean> entry : this.beans.entrySet())
        {
            try
            {
                entry.getValue().prepare();
            }
            catch (Exception e)
            {
                System.out.println("parse bean " + entry.getKey() + " failed");
                e.printStackTrace();
            }
        }
        // 去除前端使用的Table和Bean;
        HashSet<String> tmpBeanSet = new HashSet<>();
        for (Table table : tables.values())
        {
            if (table.getDataSyncType() != 1 && table.getDataSyncType() != 2)
            {
                continue;
            }
            Bean bean = this.beans.get(table.getValueType().getName());
            addBean(bean, tmpBeanSet);
        }
        ArrayList<String> deleteBeanNames = new ArrayList<>();
        for (Map.Entry<String, Bean> entry : this.beans.entrySet())
        {
            if ("client".equalsIgnoreCase(entry.getValue().getUse()) && !tmpBeanSet.contains(entry.getKey()))
            {
                deleteBeanNames.add(entry.getKey());
            }
        }
        for (String deleteBeanName : deleteBeanNames)
        {
            this.beans.remove(deleteBeanName);
        }
    }

    private void addBean(Bean bean, HashSet<String> beans)
    {
        beans.add(bean.getName());
        for (Variable value : bean.getVariables().values())
        {
            Type type = value.getType();
            if (type.isBasicType())
            {
                continue;
            }
            if (type instanceof Bean)
            {
                addBean(this.beans.get(value.getType().getName()), beans);
            }
            else if (type instanceof TypeMap)
            {
                if (!((TypeMap)type).getValueType().isBean())
                {
                    continue;
                }
                addBean(this.beans.get(((TypeMap)type).getValueType().getName()), beans);

            }
            else if (type instanceof TypeList)
            {
                if (!((TypeList)type).getValueType().isBean())
                {
                    continue;
                }
                addBean(this.beans.get(((TypeList)type).getValueType().getName()), beans);

            }
            else if (type instanceof TypeCollection)
            {
                if (!((TypeCollection)type).getValueType().isBean())
                {
                    continue;
                }
                addBean(this.beans.get(((TypeCollection)type).getValueType().getName()), beans);

            }
            else
            {
                System.out.printf("不支持的类型:%s", type.getName());
            }
        }
    }

    public void genCode(String dir, boolean isOceanLite, boolean isOnlyMemory) throws Exception
    {
        dir = Utils.normalizeDirName(dir) + "ocean/";
        this.isOceanLite = isOceanLite;
        this.isOnlyMemory = isOnlyMemory;

        for (Map.Entry<String, Table> entry : this.tables.entrySet())
        {
            Table table = entry.getValue();

            String path = dir + "table/" + table.getName() + ".java";
            File file = new File(path);
            file.getParentFile().mkdirs();
            PrintStream ps = new PrintStream(file);
            new oceangen.TableGen(ps, table).gen(packageParent);
            ps.flush();
            ps.close();
        }

        for (Map.Entry<String, Bean> entry : this.beans.entrySet())
        {
            Bean bean = entry.getValue();
            String path = dir + "bean/" + bean.getName() + ".java";
            File file = new File(path);
            file.getParentFile().mkdirs();
            PrintStream ps = new PrintStream(file);
            new oceangen.BeanGen(ps, bean).gen(packageParent);
            ps.flush();
            ps.close();
        }

        String path = dir + "table/Tables.java";
        File file = new File(path);
        file.getParentFile().mkdirs();
        PrintStream ps = new PrintStream(file);
        new AllTablesGen(ps).gen(packageParent);
        ps.flush();
        ps.close();

    }

    public void genDataSync(String dir) throws FileNotFoundException
    {
        dir = Utils.normalizeDirName(dir) + "ocean/datasync/";
        final String packageName = packageParent + ".ocean.datasync";
        for (Map.Entry<String, Table> entry : this.tables.entrySet())
        {
            Table table = entry.getValue();
            if (table.getDataSyncType() != 1 && table.getDataSyncType() != 2)
            {
                continue;
            }
            String path = dir + "batchoperator/" + table.getName() + "Adapter" + ".java";
            File file = new File(path);
            file.getParentFile().mkdirs();
            PrintStream ps = new PrintStream(file);
            new BatchOperator(ps, table).gen(packageParent);
            ps.flush();
            ps.close();
            if (table.getDataSyncType() != 2)
            {
                continue;
            }
            path = dir + "/singleoperator/" + table.getName() + "Adapter" + ".java";
            file = new File(path);
            file.getParentFile().mkdirs();
            ps = new PrintStream(file);
            new SingleOperator(ps, table).gen(packageParent);
            ps.flush();
            ps.close();
        }

        String path = dir + "TableTypeEnum.java";
        File file = new File(path);
        file.getParentFile().mkdirs();
        PrintStream ps = new PrintStream(file);
        new TableTypeEnum(ps).gen(packageParent);
        ps.flush();
        ps.close();

        path = dir + "AdapterBase.java";
        file = new File(path);
        file.getParentFile().mkdirs();
        ps = new PrintStream(file);
        new AdapterBase(ps).gen(packageName);
        ps.flush();
        ps.close();

        path = dir + "batchoperator/BatchOperate.java";
        file = new File(path);
        file.getParentFile().mkdirs();
        ps = new PrintStream(file);
        new BatchOperate(ps).gen(packageName);
        ps.flush();
        ps.close();

        path = dir + "singleoperator/SingleOperate.java";
        file = new File(path);
        file.getParentFile().mkdirs();
        ps = new PrintStream(file);
        new SingleOperate(ps).gen(packageName);
        ps.flush();
        ps.close();
    }

    public void genDbMetaXml(String dir) throws Exception
    {
        dir = Utils.normalizeDirName(dir);
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();
        Element root = doc.createElement("meta");
        doc.appendChild(root);

        Set<String> beanNames = new HashSet<>();
        List<Table> sortedTableList = tables.values().stream().sorted(Comparator.comparing(Table::getName)).collect(Collectors.toList());
        for (Table table : sortedTableList)
        {
            if ("local".equals(table.getPersist()))
            {
                continue;
            }

            table.genMetaXml(doc, root);

            if (table.getValueType() instanceof Bean)
            {
                beanNames.add(table.getValueType().getName());
            }
        }

        Set<Bean> generated = new HashSet<>();
        boolean changed = true;
        while (changed)
        {
            changed = false;

            for (Bean bean : beans.values())
            {
                if (generated.contains(bean))
                {
                    continue;
                }

                if (!beanNames.contains(bean.getName()))
                {
                    continue;
                }

                for (Variable v : bean.getVariables().values())
                {
                    if (v.getType() instanceof Bean)
                    {
                        changed = beanNames.add(v.getType().getName()) || changed;
                    }

                    if (v.getValueType() != null && v.getValueType().length() > 0)
                    {
                        Type valueType = Type.get(v.getValueType(), null, null);
                        if (valueType instanceof Bean)
                        {
                            changed = beanNames.add(valueType.getName()) || changed;
                        }
                    }
                }

                bean.genMetaXml(doc, root);
                generated.add(bean);
            }
        }

        TransformerFactory tFactory = TransformerFactory.newInstance();
        Transformer transformer = tFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "utf-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        DOMSource source = new DOMSource(doc);
        StreamResult result = new StreamResult(new File(dir + "ocean.meta.xml"));
        transformer.transform(source, result);
    }

    public Bean getBean(String name)
    {
        return beans.get(name);
    }

}
