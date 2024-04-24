package oceangen;

import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.Variable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class Table
{
    private static int NEXT_ID = 1024;

    private final String name;
    private final int id;
    private final boolean isDoubleKeys;
    private final String keyType;
    private final String firstKeyType;
    private final String secondKeyType;
    private final String valueType;
    private final String persist;
    private final int recordCache = -1;
    private final int pageCache = -1;
    private final int hashBucketNum = -1;
    private final String lockName;
    private final boolean increment;
    private final int cacheSize;

    private Type keyVariableType;
    private Type firstKeyVariableType;
    private Type secondKeyVariableType;
    private Type valueVariableType;

    private int dataSyncType;
    private String firstMapVariableName;
    private String firstMapKeyType;
    private String firstMapValueType;
    private String protocolType;

    public Table(Element element, PersistChange persistChange, int defaultCache, String use)
    {
        String str = element.getAttribute("name");
        if (!Utils.checkName(str))
        {
            throw new RuntimeException("table name : " + str + " is reserved");
        }
        this.name = Character.toUpperCase(str.charAt(0)) + str.substring(1);
        this.id = NEXT_ID++;

        this.isDoubleKeys = element.getAttribute("key").contains(",");
        this.keyType = isDoubleKeys ? "string" : element.getAttribute("key");
        this.firstKeyType = isDoubleKeys ? element.getAttribute("key").split(",")[0] : null;
        this.secondKeyType = isDoubleKeys ? element.getAttribute("key").split(",")[1] : null;

        this.valueType = element.getAttribute("value");
        this.persist = persistChange.change(element.getAttribute("persist").toLowerCase());
        Set<String> persistTypeSet = Set.of("memory", "file", "session", "local", "mongodb");
        if (!persistTypeSet.contains(persist))
        {
            throw new RuntimeException("wrong persist " + persist);
        }
        this.lockName = element.hasAttribute("lock") ? element.getAttribute("lock") : this.name.toLowerCase();
        this.increment = element.hasAttribute("increment") && Boolean.parseBoolean(element.getAttribute("increment"));
        if (this.increment && !"long".equals(this.keyType))
        {
            throw new RuntimeException("only long key can increment");
        }

        this.cacheSize = element.hasAttribute("cache") ? Integer.parseInt(element.getAttribute("cache")) : defaultCache;
        this.dataSyncType = element.hasAttribute("dataSyncType") ? Integer.parseInt(element.getAttribute("dataSyncType")) : 0;
        this.protocolType = element.hasAttribute("protocolType") ? element.getAttribute("protocolType") : "";
    }

    public String getName()
    {
        return this.name;
    }

    public void prepare(Map<String, Bean> beans)
    {
        keyVariableType = Type.get(keyType, null, null);
        if (!keyVariableType.isBasicType())
        {
            throw new RuntimeException("key of table must be basic type");
        }

        if (isDoubleKeys)
        {
            firstKeyVariableType = Type.get(firstKeyType, null, null);
            if (!keyVariableType.isBasicType())
            {
                throw new RuntimeException("first key of table must be basic type");
            }

            secondKeyVariableType = Type.get(secondKeyType, null, null);
            if (!keyVariableType.isBasicType())
            {
                throw new RuntimeException("second key of table must be basic type");
            }
        }

        valueVariableType = Type.get(valueType, null, null);
        if (!"local".equalsIgnoreCase(persist))
        {
            if (valueVariableType.isBean() && ((Bean)valueVariableType).isAny())
            {
                throw new RuntimeException("only local table support bean of any type");
            }
        }
        if (dataSyncType == 1 || dataSyncType == 2)
        { // modify dataSyncType
            Bean bean = beans.get(valueVariableType.getName());
            dataSyncType = 1;
            Optional<Map.Entry<String, Variable>> first = bean.getVariables().entrySet().stream().findFirst();
            if (first.isPresent())
            {
                Variable v = first.get().getValue();
                if (!v.getKeyType().isEmpty() && !v.getValueType().isEmpty())
                {
                    dataSyncType = 2;
                }
            }
        }
        if (dataSyncType == 2)
        {
            Bean bean = OceanGenManager.getInstance().getBean(valueType);
            Optional<Map.Entry<String, Variable>> first = bean.getVariables().entrySet().stream().findFirst();
            if (first.isEmpty())
            {
                throw new RuntimeException(String.format("table: %s single operator 的bean: %s不存在map"));
            }
            Map.Entry<String, Variable> entry = first.get();
            firstMapVariableName = entry.getKey();
            firstMapKeyType = entry.getValue().getKeyType();
            if ("int".equals(firstMapKeyType))
            {
                firstMapKeyType = "Integer";
            }
            else if ("long".equals(firstMapKeyType))
            {
                firstMapKeyType = "Long";
            }
            firstMapValueType = entry.getValue().getValueType();
        }
    }

    public Type getKeyType()
    {
        return this.keyVariableType;
    }

    public String getRawKeyType()
    {
        return keyType;
    }

    public Type getValueType()
    {
        return this.valueVariableType;
    }

    public String getRawValueType()
    {
        return valueType;
    }

    public int getId()
    {
        return id;
    }

    public String getPersist()
    {
        return persist;
    }

    public String getLockName()
    {
        return lockName;
    }

    public boolean isIncrement()
    {
        return increment;
    }

    public int getCacheSize()
    {
        return cacheSize;
    }

    public boolean isCacheable()
    {
        return "file".equals(persist) || "mongodb".equals(persist);
    }

    public boolean isBeanValue()
    {
        return valueVariableType.isBean();
    }

    public int getRecordCache()
    {
        return recordCache;
    }

    public int getPageCache()
    {
        return pageCache;
    }

    public int getHashBucketNum()
    {
        return hashBucketNum;
    }

    public int getDataSyncType()
    {
        return dataSyncType;
    }

    public String getFirstMapVariableName()
    {
        return firstMapVariableName;
    }

    public String getFirstMapKeyType()
    {
        return firstMapKeyType;
    }

    public String getFirstMapValueType()
    {
        return firstMapValueType;
    }

    public String getProtocolType()
    {
        return protocolType;
    }

    public void genMetaXml(Document doc, Element root)
    {
        Element element = doc.createElement("table");
        element.setAttribute("name", getName());
        element.setAttribute("id", String.valueOf(id));
        element.setAttribute("lock_name", lockName);
        element.setAttribute("persist", persist);
        element.setAttribute("key", keyVariableType.getName());
        element.setAttribute("value", valueVariableType.getName());

        if (recordCache > 0)
        {
            element.setAttribute("record_cache", Integer.toString(recordCache));
        }

        if (pageCache > 0)
        {
            element.setAttribute("page_cache", Integer.toString(pageCache));
        }

        if (hashBucketNum > 0)
        {
            element.setAttribute("hash_bucket", Integer.toString(hashBucketNum));
        }

        root.appendChild(element);
    }

    public boolean isDoubleKeys()
    {
        return isDoubleKeys;
    }

    public Type getFirstKeyVariableType()
    {
        return firstKeyVariableType;
    }

    public Type getSecondKeyVariableType()
    {
        return secondKeyVariableType;
    }
}
