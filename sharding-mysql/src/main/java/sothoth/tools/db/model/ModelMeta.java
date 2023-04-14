package sothoth.tools.db.model;

import org.apache.shardingsphere.api.sharding.ShardingAlgorithm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.tools.db.DbColumn;
import sothoth.tools.db.DbIndex;
import sothoth.tools.db.DbTable;
import sothoth.tools.db.annotation.Column;
import sothoth.tools.db.annotation.Id;
import sothoth.tools.db.annotation.Ignore;
import sothoth.tools.db.annotation.Index;
import sothoth.tools.db.annotation.Table;
import sothoth.tools.db.shared.NullShardingAlgorithm;
import sothoth.tools.db.shared.ShardingRule;
import sothoth.tools.db.shared.ShardingUtil;
import sothoth.tools.db.shared.SharedConfig;
import sothoth.tools.db.tools.ClassInfo;
import sothoth.tools.db.tools.FieldInfo;
import sothoth.tools.db.tools.StringUtils;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 实体结构解析结果 Created by admin on 2018/12/10.
 */
public class ModelMeta
{
    private static final Logger LOGGER = LoggerFactory.getLogger(ModelMeta.class);

    private DbTable table = null;

    private Map<String, DbColumn> columns = new HashMap<>();

    private Map<String, String> columnMapper = new HashMap();

    private Map<String, String> propertyMapper = new HashMap<>();

    private Map<String, Field> propertyFields = new HashMap<>();

    private SharedConfig sharedConfig = new SharedConfig();

    private String[] primaryKey = null;

    private ClassInfo classInfo = null;

    private ModelMeta()
    {
    }

    public static ModelMeta parse(Class<?> model)
    {
        ModelMeta meta = new ModelMeta();
        meta.classInfo = ClassInfo.from(model);

        Table table = meta.classInfo.getAnnotation(Table.class);

        DbTable dbTable = new DbTable();

        if (table == null)
        {
            dbTable.setTblName(model.getSimpleName());
        }
        else
        {
            dbTable.setTblName(StringUtils.isBlank(table.name()) ? model.getSimpleName() : table.name());
            Index[] indexes = table.indexes();
            for (Index index : indexes)
            {
                DbIndex dbIndex = parseIndexMetaToDbIndex(index);
                dbTable.addIndex(dbIndex);
            }
            dbTable.setCharacter(table.character());
            dbTable.setEngine(table.engine());
        }
        meta.table = dbTable;

        List<FieldInfo> fieldInfoList = meta.classInfo.getFieldInfoList();
        List<String> primaryKeyList = new ArrayList<>();
        for (FieldInfo fieldInfo : fieldInfoList)
        {
            if (fieldInfo.isFinalField() || fieldInfo.isStaticField())
            {
                continue;
            }

            if (fieldInfo.getField().getAnnotation(Ignore.class) != null)
            {
                continue;
            }

            DbColumn dbColumn = parseColumnMetaToDbColumn(fieldInfo.getField());

            DbIndex dbIndex = parseIndexMetaToDbIndex(fieldInfo.getField(), dbColumn);

            if (dbIndex != null)
            {
                meta.getTable().addIndex(dbIndex);
            }

            meta.columns.put(dbColumn.getName(), dbColumn);
            meta.columnMapper.put(dbColumn.getName(), fieldInfo.getFieldName());
            meta.propertyMapper.put(fieldInfo.getFieldName(), dbColumn.getName());
            if (dbColumn.isKey())
            {
                primaryKeyList.add(dbColumn.getName());
            }
            meta.propertyFields.put(fieldInfo.getFieldName(), fieldInfo.getField());
        }
        meta.primaryKey = primaryKeyList.toArray(new String[0]);

        ShardingRule shardingRule = model.getAnnotation(ShardingRule.class);

        try
        {
            if (shardingRule != null)
            {
                if (!StringUtils.isBlank(shardingRule.shardingDBKey()) && !NullShardingAlgorithm.class.isAssignableFrom(shardingRule.shardingDBAlgorithm()))
                {
                    ShardingAlgorithm dbAlgorithm = ShardingUtil.getShardingDBAlgorithm(shardingRule);
                    meta.sharedConfig.setDbAlgorithm(dbAlgorithm);
                    meta.sharedConfig.setShardingDbColumn(shardingRule.shardingDBKey());
                }

                if (!StringUtils.isBlank(shardingRule.shardingTableKey()) && !NullShardingAlgorithm.class
                                                                                      .isAssignableFrom(shardingRule.shardingTableAlgorithm()))
                {
                    ShardingAlgorithm tableAlgorithm = ShardingUtil.getShardingTableAlgorithm(shardingRule);
                    meta.sharedConfig.setShardingTableColumn(shardingRule.shardingTableKey());
                    meta.sharedConfig.setTableAlgorithm(tableAlgorithm);
                    meta.sharedConfig.setTableCount(ShardingUtil.getTableCount(shardingRule));
                }
            }
        }
        catch (Exception e)
        {
            LOGGER.error("error", e);
        }

        return meta;
    }

    private static DbIndex parseIndexMetaToDbIndex(Index index)
    {

        String name = index.name();

        if (StringUtils.isBlank(name))
        {
            name = DbIndex.INDEX_PREFIX + StringUtils.join(index.fields(), DbIndex.INDEX_SPLIT);
        }

        return new DbIndex(name, index.fields(), index.type(), index.methodType(), index.remark());
    }

    private static DbIndex parseIndexMetaToDbIndex(Field field, DbColumn column)
    {

        Index index = field.getAnnotation(Index.class);

        if (index == null)
        {
            return null;
        }

        String name = index.name();

        if (StringUtils.isBlank(name))
        {
            name = DbIndex.INDEX_PREFIX + column.getName();
        }

        return new DbIndex(name, new String[] {column.getName()}, index.type(), index.methodType(), index.remark());
    }

    private static DbColumn parseColumnMetaToDbColumn(Field field)
    {
        Column columnAnnotation = field.getAnnotation(Column.class);

        DbColumn column = new DbColumn();

        Id id = field.getAnnotation(Id.class);

        if (id != null)
        {
            column.setKey(true);
        }

        column.setType(field.getType());

        if (columnAnnotation == null)
        {
            column.setName(field.getName());
            column.setDbType(convertToDbType(field.getType()));
        }
        else
        {
            if (StringUtils.isBlank(columnAnnotation.name()))
            {
                column.setName(field.getName());
            }
            else
            {
                column.setName(columnAnnotation.name());
            }
            column.setDbType(StringUtils.isBlank(columnAnnotation.dbType()) ? convertToDbType(field.getType()) : columnAnnotation.dbType());
            column.setIdentity(columnAnnotation.auto());
            column.setNullable(!columnAnnotation.notnull());
            column.setKey(columnAnnotation.key());
            column.setLength(columnAnnotation.length());
            column.setCharacter(columnAnnotation.character());
        }
        return column;
    }

    @SuppressWarnings("checkstyle:ReturnCount")
    private static String convertToDbType(Class type)
    {
        if (Short.class.isAssignableFrom(type) || Short.TYPE == type)
        {
            return "SMALLINT";
        }

        if (Integer.class.isAssignableFrom(type) || Integer.TYPE == type)
        {
            return "INT";
        }
        if (Boolean.class.isAssignableFrom(type) || Boolean.TYPE == type)
        {
            return "BIT";
        }
        if (java.util.Date.class.isAssignableFrom(type))
        {
            return "DATETIME";
        }
        if (BigDecimal.class.isAssignableFrom(type))
        {
            return "DECIMAL";
        }
        if (Double.class.isAssignableFrom(type) || Double.TYPE == type)
        {
            return "DOUBLE";
        }
        if (Float.class.isAssignableFrom(type) || Float.TYPE == type)
        {
            return "FLOAT";
        }
        if (Long.class.isAssignableFrom(type) || Long.TYPE == type)
        {
            return "BIGINT";
        }
        if (Byte.class.isAssignableFrom(type) || Byte.TYPE == type)
        {
            return "TINYINT";
        }
        if (Byte[].class.isAssignableFrom(type))
        {
            return "LONGBLOB";
        }
        if (String.class.isAssignableFrom(type))
        {
            return "VARCHAR";
        }
        return ColumnDbType.BLOB.name();
    }

    public List<DbColumn> getDbColumns()
    {
        return new ArrayList<>(columns.values());
    }

    public String getColumnName(String propertyName)
    {
        return propertyMapper.get(propertyName);
    }

    public Class<?> getPropertyType(String propertyName)
    {
        return classInfo.getFieldInfoMap().get(propertyName).getFieldType();
    }

    public String getPropertyName(String columnName)
    {
        return columnMapper.get(columnName);
    }

    public boolean hasColumnLabel(String name)
    {
        return columnMapper.containsKey(name);
    }

    public DbTable getTable()
    {
        return this.table;
    }

    public String getTableName()
    {
        return this.table.getTblName();
    }

    public SharedConfig getSharedConfig()
    {
        return sharedConfig;
    }

    public String[] getPrimaryKey()
    {
        return primaryKey;
    }

    public Class<?> getColumnType(String key)
    {
        String propertyKey = columnMapper.get(key);

        return propertyFields.get(propertyKey).getType();
    }
}
