package oceangen;

import freemarker.cache.ClassTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.TypeCollection;
import oceangen.types.TypeList;
import oceangen.types.TypeMap;
import oceangen.types.Variable;
import oceangen.visitor.Assign;
import oceangen.visitor.BoxingName;
import oceangen.visitor.ChangeClassName;
import oceangen.visitor.Define;
import oceangen.visitor.Getter;
import oceangen.visitor.IdSetter;
import oceangen.visitor.InitSetter;
import oceangen.visitor.Marshal;
import oceangen.visitor.Modify;
import oceangen.visitor.Setter;
import oceangen.visitor.SetterWithoutTransaction;
import oceangen.visitor.Unmarshal;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class OceanGenManager
{
    private static final OceanGenManager INSTANCE = new OceanGenManager();
    private String packageParent;
    private String use;
    private Map<String, Table> tables = new HashMap<>();
    private Map<Integer, Table> id2table = new HashMap<>();
    private Map<String, Bean> beans = new HashMap<>();
    private Set<String> tableValueBean = new HashSet<>();
    private boolean isOceanLite = false;
    private boolean isOnlyMemory = false;
    Configuration cfg = null;

    OceanGenManager()
    {
        cfg = new Configuration(Configuration.DEFAULT_INCOMPATIBLE_IMPROVEMENTS);
        cfg.setTemplateLoader(new ClassTemplateLoader(OceanGenManager.class, "/templates"));
        cfg.setDefaultEncoding("UTF-8");
    }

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
                    if (!"true".equals(dataSyncType))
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

    public void prepare(boolean isBsId)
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
                entry.getValue().prepare(beans);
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
                bean.getVariables().put("lastUpdateTime__", new Variable("lastUpdateTime__", "long", true));
                if (!isBsId)
                {
                    bean.getVariables().put("tableKey__", new Variable("tableKey__", keyType, true));
                }
                else
                {
                    // 拼接bsId
                    bean.getVariables().put("tableKey__", new Variable("tableKey__", "string", true));
                }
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
            if (!table.isDataSyncType())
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

    public void genCode(String dir, boolean isOceanLite, boolean isOnlyMemory, boolean isBsId) throws Exception
    {
        dir = Utils.normalizeDirName(dir) + "ocean/";
        this.isOceanLite = isOceanLite;
        this.isOnlyMemory = isOnlyMemory;

        Template tableModelTemplate = null;
        Template doubleKeyTableModelTemplate = null;
        Template beanModelTemplate = null;
        Template allTablesBeanModelTemplate = null;
        if (!isBsId)
        {
            tableModelTemplate = cfg.getTemplate("table.ftl");
            doubleKeyTableModelTemplate = cfg.getTemplate("doubleKeysTable.ftl");
            beanModelTemplate = cfg.getTemplate("bean.ftl");
            allTablesBeanModelTemplate = cfg.getTemplate("allTables.ftl");
        }
        else
        {
            tableModelTemplate = cfg.getTemplate("tableBs.ftl");
            beanModelTemplate = cfg.getTemplate("beanBs.ftl");
            allTablesBeanModelTemplate = cfg.getTemplate("allTablesBs.ftl");
        }

        for (Map.Entry<String, Table> entry : this.tables.entrySet())
        {
            Table table = entry.getValue();
            genTable(dir, table.isDoubleKeys() ? doubleKeyTableModelTemplate : tableModelTemplate, table);
        }

        for (Map.Entry<String, Bean> entry : this.beans.entrySet())
        {
            Bean bean = entry.getValue();
            genBean(dir, beanModelTemplate, bean);
        }

        genAllTables(dir, allTablesBeanModelTemplate);

    }

    private void genAllTables(String dir, Template allTablesBeanModelTemplate) throws Exception
    {
        Map<String, Object> beanMetaData = new HashMap<>();
        List<String> tableNames = new ArrayList<>(tables.keySet());
        beanMetaData.put("tableNames", tableNames);
        beanMetaData.put("packageName", packageParent);
        String path = dir + "table/Tables.java";
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);

        allTablesBeanModelTemplate.process(beanMetaData, out);
        fos.close();
        out.close();

        file.getParentFile().mkdirs();

    }

    private void genBean(String dir, Template beanModelTemplate, Bean bean) throws TemplateException, IOException
    {
        Map<String, Object> beanMetaData = new HashMap<>();
        beanMetaData.put("beanName", bean.getName());
        beanMetaData.put("packageName", packageParent);
        beanMetaData.put("isId", bean.getVariables().values().stream().anyMatch(Variable::isId));
        beanMetaData.put("enums", bean.getEnums());

        List<String> variablesDefinitions = new ArrayList<>();
        {
            for (Map.Entry<String, Variable> e : bean.getVariables().entrySet())
            {
                Variable variable = e.getValue();
                Type type = variable.getType();
                String varName = variable.getName();
                List<String> args = Arrays.asList("this", "\"" + varName + "\"", "null");
                SimpleGenerator gen = new SimpleGenerator();
                type.accept(new Define("private ", varName, args, true, gen.ps));
                variablesDefinitions.addAll(Utils.splitGenCode(gen.genCode()));
            }
        }
        beanMetaData.put("variablesDefinitions", variablesDefinitions);
        beanMetaData.put("variables", bean.getVariables().values());

        List<String> getters = new ArrayList<>();
        for (Map.Entry<String, Variable> e : bean.getVariables().entrySet())
        {
            SimpleGenerator gen = new SimpleGenerator();
            e.getValue().getType().accept(new Getter(e.getKey(), gen));
            getters.addAll(Utils.splitGenCode(gen.genCode()));
        }
        beanMetaData.put("getters", getters);

        List<String> setters = new ArrayList<>();
        bean.getVariables().forEach((k, v) -> {
            Type type = v.getType();
            if (type.isBasicType())
            {
                if (v.isId())
                {
                    SimpleGenerator gen = new SimpleGenerator();
                    type.accept(new IdSetter(k, gen));
                    setters.addAll(Utils.splitGenCode(gen.genCode()));
                }
                else
                {
                    {
                        SimpleGenerator gen = new SimpleGenerator();
                        type.accept(new Setter(k, bean.getName(), gen));
                        setters.addAll(Utils.splitGenCode(gen.genCode()));
                    }
                    {
                        SimpleGenerator gen = new SimpleGenerator();
                        type.accept(new InitSetter(k, gen));
                        setters.addAll(Utils.splitGenCode(gen.genCode()));
                    }
                }
            }
            else
            {
                SimpleGenerator gen = new SimpleGenerator();
                type.accept(new SetterWithoutTransaction(k, gen));
                setters.addAll(Utils.splitGenCode(gen.genCode()));
            }
        });
        beanMetaData.put("setters", setters);

        List<String> marshals = new ArrayList<>();
        if (!bean.isAny())
        {
            bean.getVariables().forEach((key, value) -> {
                if (!value.isId())
                {
                    SimpleGenerator generator = new SimpleGenerator();
                    value.getType().accept(new Marshal("this." + key, generator));
                    marshals.addAll(Utils.splitGenCode(generator.genCode()));
                }
            });
        }
        beanMetaData.put("marshals", marshals);

        List<String> unmarshalList = new ArrayList<>();
        bean.getVariables().forEach((key, value) -> {
            if (!value.isId())
            {
                SimpleGenerator simpleGenerator = new SimpleGenerator();
                value.getType().accept(new Unmarshal("this." + key, simpleGenerator));
                unmarshalList.addAll(Utils.splitGenCode(simpleGenerator.genCode()));
            }
        });
        beanMetaData.put("unmarshalList", unmarshalList);

        List<String> modifyList = new ArrayList<>();
        bean.getVariables().forEach((key, value) -> {
            if (!value.isId())
            {
                SimpleGenerator simpleGenerator = new SimpleGenerator();
                value.getType().accept(new Modify(key, simpleGenerator));
                modifyList.addAll(Utils.splitGenCode(simpleGenerator.genCode()));
            }
        });
        beanMetaData.put("modifyList", modifyList);

        List<String> valueMap = new ArrayList<>();
        bean.getVariables().forEach((key, value) -> {
            valueMap.add("map.put(\"" + key + "\", " + value.getName() + ");");
        });
        beanMetaData.put("valueMap", valueMap);

        List<String> changes = new ArrayList<>();
        bean.getVariables().forEach((key, value) -> {
            if (!value.isId())
            {
                changes.add(String.format("changesMap.put(\"%s\", new %s());", key, ChangeClassName.get(value.getType())));
            }
        });
        beanMetaData.put("changes", changes);

        StringBuilder toString = new StringBuilder();
        bean.getVariables().forEach((key, value) -> {
            toString.append(key).append("=\" + ").append(key).append(" + \",");
        });
        beanMetaData.put("toString", toString.substring(0, toString.length() - 2));

        List<String> assigns = new ArrayList<>();
        bean.getVariables().forEach((key, value) -> {
            SimpleGenerator gen = new SimpleGenerator();
            value.getType().accept(new Assign("data." + key, "this." + key, key, "null", gen));
            assigns.addAll(Utils.splitGenCode(gen.genCode()));
        });
        beanMetaData.put("assigns", assigns);
        beanMetaData.put("mapDataList", bean.getMapDataList());
        beanMetaData.put("needSync", bean.isNeedSync());
        boolean modifyNonMap = false;
        if (bean.isNeedSync() && tableValueBean.contains(bean.getName()))
        {
            modifyNonMap = true;
            List<String> modifyNonMapList = new ArrayList<>();
            bean.getVariables().forEach((key, value) -> {
                if (!value.isId() && !value.typeName().equals("map"))
                {
                    SimpleGenerator simpleGenerator = new SimpleGenerator();
                    value.getType().accept(new Modify(key, simpleGenerator));
                    modifyNonMapList.addAll(Utils.splitGenCode(simpleGenerator.genCode()));
                }
            });
            beanMetaData.put("modifyNonMapList", modifyNonMapList);
        }
        beanMetaData.put("modifyNonMap", modifyNonMap);

        String path = dir + "bean/" + bean.getName() + ".java";
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);

        beanModelTemplate.process(beanMetaData, out);
        fos.close();
        out.close();
    }

    private void genTable(String dir, Template tableModelTemplate, Table table) throws TemplateException, IOException
    {
        Map<String, Object> tableMetaData = new HashMap<>();
        tableMetaData.put("tableName", table.getName());
        tableMetaData.put("packageName", packageParent);
        tableMetaData.put("innerTableName", table.getName().toLowerCase());
        tableMetaData.put("tableId", String.valueOf(table.getId()));
        tableMetaData.put("lockName", table.getLockName());
        tableMetaData.put("isMemory", String.valueOf(table.getPersist().equals("memory")));
        tableMetaData.put("valueType", BoxingName.get(table.getValueType()));
        tableMetaData.put("keyType", BoxingName.get(table.getKeyType()));
        tableMetaData.put("isValueBeanType", String.valueOf(table.getValueType().isBean()));
        tableMetaData.put("isIncrement", table.isIncrement());
        tableMetaData.put("cacheSize", String.valueOf(table.getCacheSize()));
        {
            SimpleGenerator gen = new SimpleGenerator();
            table.getKeyType().accept(new Unmarshal("key", gen));
            tableMetaData.put("unmarshalKey", Utils.splitGenCode(gen.genCode()));
        }
        {
            SimpleGenerator gen = new SimpleGenerator();
            table.getValueType().accept(new Unmarshal("value", gen));
            tableMetaData.put("unmarshalValue", Utils.splitGenCode(gen.genCode()));
        }
        {
            SimpleGenerator gen = new SimpleGenerator();
            table.getKeyType().accept(new Define("", "key", gen.ps));
            tableMetaData.put("defineKey", Utils.splitGenCode(gen.genCode()));
        }
        {
            SimpleGenerator gen = new SimpleGenerator();
            table.getValueType().accept(new Define("", "value", gen.ps));
            tableMetaData.put("defineValue", Utils.splitGenCode(gen.genCode()));
        }
        if (table.isDoubleKeys())
        {
            tableMetaData.put("firstKeyType", BoxingName.get(table.getFirstKeyVariableType()));
            tableMetaData.put("secondKeyType", BoxingName.get(table.getSecondKeyVariableType()));
            {
                SimpleGenerator gen = new SimpleGenerator();
                table.getFirstKeyVariableType().accept(new Unmarshal("key1", gen));
                tableMetaData.put("unmarshalKey1", Utils.splitGenCode(gen.genCode()));
            }
            {
                SimpleGenerator gen = new SimpleGenerator();
                table.getSecondKeyVariableType().accept(new Unmarshal("key2", gen));
                tableMetaData.put("unmarshalKey2", Utils.splitGenCode(gen.genCode()));
            }
            {
                SimpleGenerator gen = new SimpleGenerator();
                table.getFirstKeyVariableType().accept(new Define("", "key1", gen.ps));
                tableMetaData.put("defineKey1", Utils.splitGenCode(gen.genCode()));
            }
            {
                SimpleGenerator gen = new SimpleGenerator();
                table.getSecondKeyVariableType().accept(new Define("", "key2", gen.ps));
                tableMetaData.put("defineKey2", Utils.splitGenCode(gen.genCode()));
            }
        }

        String path = dir + "table/" + table.getName() + ".java";
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);
        tableModelTemplate.process(tableMetaData, out);
        fos.close();
        out.close();
    }

    public void genDataSync(String dir) throws Exception
    {
        dir = Utils.normalizeDirName(dir) + "ocean/datasync/";
        final String packageName = packageParent + ".ocean.datasync";
        for (Map.Entry<String, Table> entry : this.tables.entrySet())
        {
            Table table = entry.getValue();
            if (!table.isDataSyncType())
            {
                continue;
            }

            Map<String, Object> tableMetaData = new HashMap<>();
            tableMetaData.put("tableName", table.getName());
            tableMetaData.put("packageName", packageParent);
            tableMetaData.put("className", table.getName() + "Adapter");
            tableMetaData.put("tableKeyType", BoxingName.get(table.getKeyType()));
            tableMetaData.put("tableValueBoxingName", BoxingName.get(table.getValueType()));

            String path = dir + "batchoperator/" + table.getName() + "Adapter" + ".java";
            File file = new File(path);
            file.getParentFile().mkdirs();
            {
                Template tableModelTemplate = cfg.getTemplate("batchOperator.ftl");
                FileOutputStream fos = new FileOutputStream(file);
                OutputStreamWriter out = new OutputStreamWriter(fos);
                tableModelTemplate.process(tableMetaData, out);
                fos.close();
                out.close();
            }

            if (table.getMapDataList().isEmpty())
            {
                continue;
            }

            tableMetaData.put("mapDataList", table.getMapDataList());

            path = dir + "/singleoperator/" + table.getName() + "Adapter" + ".java";
            file = new File(path);
            file.getParentFile().mkdirs();

            {
                Template tableModelTemplate = cfg.getTemplate("singleOperator.ftl");
                FileOutputStream fos = new FileOutputStream(file);
                OutputStreamWriter out = new OutputStreamWriter(fos);
                tableModelTemplate.process(tableMetaData, out);
                fos.close();
                out.close();
            }
        }

        genTableTypeEnum(dir + "TableTypeEnum.java");
        genAdapterBase(dir + "AdapterBase.java");
        genBatchOperate(dir + "batchoperator/BatchOperate.java");
        genBaseClass(dir + "MultiMapAdapterBase.java", "multiMapAdApterBase.ftl");
        genBaseClass(dir + "singleoperator/SingleOperate.java", "singleOperate.ftl");
    }

    private void genBatchOperate(String path) throws Exception
    {
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);

        Map<String, Object> beanMetaData = new HashMap<>();
        beanMetaData.put("packageName", packageParent);

        Template genTableTypeEnumModelTemplate = cfg.getTemplate("batchOperate.ftl");
        genTableTypeEnumModelTemplate.process(beanMetaData, out);
        fos.close();
        out.close();
    }

    private void genAdapterBase(String path) throws Exception
    {
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);

        Map<String, Object> beanMetaData = new HashMap<>();
        beanMetaData.put("packageName", packageParent);

        Template genTableTypeEnumModelTemplate = cfg.getTemplate("adapterBase.ftl");
        genTableTypeEnumModelTemplate.process(beanMetaData, out);
        fos.close();
        out.close();
    }

    private void genBaseClass(String path, String templateName) throws Exception
    {
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);

        Map<String, Object> beanMetaData = new HashMap<>();
        beanMetaData.put("packageName", packageParent);

        Template genTableTypeEnumModelTemplate = cfg.getTemplate(templateName);
        genTableTypeEnumModelTemplate.process(beanMetaData, out);
        fos.close();
        out.close();
    }

    private void genTableTypeEnum(String path) throws Exception
    {
        File file = new File(path);
        file.getParentFile().mkdirs();

        Map<String, Object> beanMetaData = new HashMap<>();
        beanMetaData.put("packageName", packageParent);

        String packageName = packageParent == null || packageParent.isEmpty() ? "" : packageParent + ".";
        packageName += "ocean.datasync";
        List<String> enums = new ArrayList<>();
        for (Table table : OceanGenManager.getInstance().getTables())
        {
            if (!table.isDataSyncType())
            {
                continue;
            }
            if (table.getMapDataList().isEmpty())
            {
                enums.add(String.format("%s(%s.batchoperator.%sAdapter.INSTANCE,null),", table.getName(), packageName, table.getName()));
            }
            else
            {
                enums.add(String.format("%s(%s.batchoperator.%sAdapter.INSTANCE,%s.singleoperator.%sAdapter.INSTANCE),", table.getName(), packageName,
                        table.getName(), packageName, table.getName()));
            }
        }
        if (!enums.isEmpty())
        {
            enums.add(";");
        }

        beanMetaData.put("enums", enums);

        Template genTableTypeEnumModelTemplate = cfg.getTemplate("tableTypeEnum.ftl");
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter out = new OutputStreamWriter(fos);
        genTableTypeEnumModelTemplate.process(beanMetaData, out);
        fos.close();
        out.close();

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

    public Set<String> getTableValueBean()
    {
        return tableValueBean;
    }

}
