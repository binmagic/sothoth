package sothoth.tools.db;

import sothoth.tools.db.index.Index;
import sothoth.tools.db.shard.ShardingTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static sothoth.tools.db.GrammarConstant.INNODB;
import static sothoth.tools.db.GrammarConstant.UTF8;

public class TableBeanMeta
{
    private final Class<?> beanClass;
    private final String tableName;
    private final Map<String, TableColumn> nameAndColumn = new HashMap<>();
    private final List<String> primaryKeyFields = new ArrayList<>();
    private final Map<String, Index> nameAndIndex = new HashMap<>();
    private final String characterSet = UTF8;
    private final String engine = INNODB;
    private final ShardingTable shardingTable;

    public TableBeanMeta(Class<?> beanClass, String tableName)
    {
        this.beanClass = beanClass;
        this.tableName = tableName;
        this.shardingTable = beanClass.getAnnotation(ShardingTable.class);
    }

    public Class<?> getBeanClass()
    {
        return beanClass;
    }

    public String getTableName()
    {
        return tableName;
    }

    public Map<String, TableColumn> getNameAndColumn()
    {
        return nameAndColumn;
    }

    public List<String> getPrimaryKeyFields()
    {
        return primaryKeyFields;
    }

    public Map<String, Index> getNameAndIndex()
    {
        return nameAndIndex;
    }

    public String getCharacterSet()
    {
        return characterSet;
    }

    public String getEngine()
    {
        return engine;
    }

    public ShardingTable getShardingTable()
    {
        return shardingTable;
    }
}
