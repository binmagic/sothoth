package sothoth.ocean.tablemodel;

import meta.common.source.Source;
import meta.common.source.Sources;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import sothoth.ocean.base.Conf;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class HotspotManger
{
    private static final HotspotManger INSTANCE = new HotspotManger();

    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");

    public static HotspotManger getInstance()
    {
        return INSTANCE;
    }

    private Map<String, Map<String, Integer>> group2MajorTables = new HashMap<>();

    private Map<String, Set<String>> group2MinorTables = new HashMap<>();
    private Map<String, String> table2Group = new HashMap<>();
    private TableManager tableManager;

    public void setTableManager(TableManager tableManager)
    {
        this.tableManager = tableManager;
    }

    public void init(Conf conf) throws Exception
    {
        setTableManager(TableManager.getInstance());
        InputStream is = null;
        try
        {
            List<Source> sourceList = Sources.loadSource(conf.getHotspotUrl(), null);
            if (sourceList.isEmpty())
            {
                throw new IllegalArgumentException(String.format("url %s can not be loaded! ", conf.getLockOrderUrl()));
            }
            is = sourceList.get(0).openStream();
        }
        catch (Exception e)
        {
            LOGGER.warn(String.format("加载热数据配置 %s失败", conf.getHotspotUrl()));
            return;
        }
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setIgnoringComments(true);
        Document doc = factory.newDocumentBuilder().parse(is);
        NodeList groups = doc.getElementsByTagName("group");
        for (int i = 0; i < groups.getLength(); i++)
        {
            Node groupNodes = groups.item(i);
            if (groupNodes.getNodeType() == Node.ELEMENT_NODE)
            {
                Element eElement = (Element)groupNodes;
                String groupName = groupNodes.getAttributes().getNamedItem("name").getNodeValue();
                {
                    NodeList majors = eElement.getElementsByTagName("major");
                    group2MajorTables.putIfAbsent(groupName, new HashMap<>());
                    for (int j = 0; j < majors.getLength(); j++)
                    {
                        Element major = (Element)majors.item(j);
                        NodeList tables = major.getElementsByTagName("table");
                        for (int k = 0; k < tables.getLength(); k++)
                        {
                            String tableName = tables.item(k).getAttributes().getNamedItem("name").getNodeValue().toLowerCase();
                            int updateTime = Integer.valueOf(tables.item(k).getAttributes().getNamedItem("updateTime").getNodeValue());
                            group2MajorTables.get(groupName).put(tableName, updateTime * 3600 * 1000);
                            table2Group.put(tableName, groupName);
                        }
                    }
                }

                {
                    NodeList minors = eElement.getElementsByTagName("minor");
                    group2MinorTables.putIfAbsent(groupName, new HashSet<>());
                    for (int j = 0; j < minors.getLength(); j++)
                    {
                        Element minor = (Element)minors.item(j);
                        NodeList tables = minor.getElementsByTagName("table");
                        for (int k = 0; k < tables.getLength(); k++)
                        {
                            String tableName = tables.item(k).getAttributes().getNamedItem("name").getNodeValue().toLowerCase();
                            group2MinorTables.get(groupName).add(tableName);
                            table2Group.put(tableName, groupName);
                        }
                    }
                }

            }
        }
    }

    public boolean needCacheChangedKey(String tableName)
    {
        String group = table2Group.get(tableName.toLowerCase());
        if (group != null)
        {
            Map<String, Integer> tableName2Time = group2MajorTables.get(group);
            return tableName2Time != null && tableName2Time.containsKey(tableName);
        }
        return false;
    }

    public int getUpdateTime(String tableName)
    {
        String group = table2Group.get(tableName.toLowerCase());
        if (group != null)
        {
            Map<String, Integer> tableName2Time = group2MajorTables.get(group);
            return tableName2Time != null ? tableName2Time.get(tableName) : -1;
        }
        return -1;
    }

    public String getTableGroup(String tableName)
    {
        return table2Group.get(tableName.toLowerCase());
    }

    public Set<String> getGroupTables(String groupName)
    {
        HashSet<String> tables = new HashSet<>();
        Map<String, Integer> table2Time = group2MajorTables.get(groupName);
        if (table2Time != null)
        {
            tables.addAll(table2Time.keySet());
        }
        tables.addAll(group2MinorTables.getOrDefault(groupName, Collections.emptySet()));
        return tables;
    }

    private final Map<String, Set<Object>> group2HotKeys = new HashMap<>();

    public void collectGroupHotKeys(String group, Collection<Object> keys)
    {
        if (group == null || keys.isEmpty())
        {
            return;
        }
        group2HotKeys.putIfAbsent(group, new HashSet<>());
        group2HotKeys.get(group).addAll(keys);
    }

    public <K> void doLoadHotData()
    {
        //        group2HotKeys
        for (Map.Entry<String, Set<Object>> entry : group2HotKeys.entrySet())
        {
            String group = entry.getKey();
            if (group2HotKeys.containsKey(group))
            {
                group2HotKeys.get(group).parallelStream().forEach(key -> {
                    Set<String> groupTables = getGroupTables(group);
                    groupTables.parallelStream().forEach(table -> {
                        Table<K, ?> t = (Table<K, ?>)this.tableManager.getTable(table);
                        t.getNoLock((K)key);
                    });

                });
            }
        }

    }
}
