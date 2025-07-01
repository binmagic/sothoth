package sothoth.tools.db;

import meta.common.util.StringUtils;
import sothoth.tools.db.column.ColumnInDb;
import sothoth.tools.db.index.Index;
import sothoth.tools.db.index.IndexInDb;
import sothoth.tools.db.shard.ShardingTable;
import sothoth.tools.db.util.JdbcUtil;
import sothoth.tools.db.util.ShardingUtil;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.shardingsphere.sharding.support.InlineExpressionParser;

import javax.sql.DataSource;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static sothoth.tools.db.GrammarConstant.PRIMARY;
import static sothoth.tools.db.util.JdbcUtil.executeSql;
import static sothoth.tools.db.util.JdbcUtil.queryList;
import static sothoth.tools.db.util.JdbcUtil.queryListWithCallback;
import static sothoth.tools.db.util.JdbcUtil.queryObject;

@AllArgsConstructor
@Slf4j
public class TableChecker
{
    private final ICheckTableFunction checkTableFunction;

    private void createTable(DataSource dataSource, TableBeanMeta tableBeanMeta, String tableName)
    {
        String createTableSql = checkTableFunction.translateCreateTable(tableName, tableBeanMeta);
        executeSql(dataSource, createTableSql);
    }

    public void checkTables(String dsName, DataSource ds, List<TableBeanMeta> allTableBeanMeta)
    {
        String dbName = getDbName(ds);
        for (TableBeanMeta tableBeanMeta : allTableBeanMeta)
        {
            ShardingTable shardingTable = tableBeanMeta.getShardingTable();
            if (shardingTable == null)
            {
                checkOneTable(ds, dbName, tableBeanMeta, tableBeanMeta.getTableName());
            } else
            {
                List<String> actualDataNodes = new InlineExpressionParser(ShardingUtil.getActualDataNodes(tableBeanMeta, shardingTable)).splitAndEvaluate();
                for (String actualDataNode : actualDataNodes)
                {
                    if (!actualDataNode.startsWith(dsName))
                    {
                        continue;
                    }
                    String tableName = actualDataNode.split("\\.")[1];
                    checkOneTable(ds, dbName, tableBeanMeta, tableName);
                }
            }
        }
    }

    private void checkOneTable(DataSource ds, String dbName, TableBeanMeta tableBeanMeta, String tableName)
    {
        log.info("check table: {},db:{}", tableName, dbName);
        if (!hasTable(ds, dbName, tableName))
        {
            createTable(ds, tableBeanMeta, tableName);
            //创建索引统一走checkIndexes
            checkIndexes(ds, dbName, tableBeanMeta, tableName);
        } else
        {
            checkColumns(ds, dbName, tableBeanMeta, tableName);
            checkIndexes(ds, dbName, tableBeanMeta, tableName);
        }
    }

    private void checkIndexes(DataSource ds, String dbName, TableBeanMeta tableBeanMeta, String tableName)
    {
        log.info("check indexes for table:{},db:{}", tableName, dbName);
        Set<String> allIndexNames = getAllIndexNames(ds, dbName, tableName);
        checkPrimaryKey(ds, dbName, tableBeanMeta, tableName);
        for (String indexName : allIndexNames)
        {
            //主键已经处理过了
            if (indexName.equalsIgnoreCase(PRIMARY))
            {
                continue;
            }
            Index index = tableBeanMeta.getNameAndIndex().get(indexName);
            IndexInDb indexInDb = getIndexInDb(ds, dbName, tableName, indexName);
            if (index == null || !indexInDbEqualsTableIndex(indexInDb, index))
            {
                dropIndex(ds, dbName, tableName, indexName);
            }
        }
        for (Map.Entry<String, Index> entry : tableBeanMeta.getNameAndIndex().entrySet())
        {
            Index index = entry.getValue();
            String name = entry.getKey();
            IndexInDb indexInDb = getIndexInDb(ds, dbName, tableName, name);
            if (indexInDb.getColumnNames().isEmpty())
            {
                createIndex(ds, dbName, tableName, index, name);
            }
        }
    }

    private void checkPrimaryKey(DataSource ds, String dbName, TableBeanMeta tableBeanMeta, String tableName)
    {
        if (tableBeanMeta.getPrimaryKeyFields().isEmpty())
        {
            log.warn("TableBeanMeta:{} has no primary key,check skip", tableBeanMeta.getTableName());
            return;
        }
        IndexInDb indexInDb = getIndexInDb(ds, dbName, tableName, PRIMARY);
        List<String> dbColumns = indexInDb.getColumnNames().stream().map(String::toLowerCase).collect(Collectors.toList());
        List<String> beanColumns = tableBeanMeta.getPrimaryKeyFields().stream().map(String::toLowerCase).collect(Collectors.toList());
        if (dbColumns.equals(beanColumns))
        {
            return;
        }
        //索引字段不为空,代表索引存在
        if (!indexInDb.getColumnNames().isEmpty())
        {
            executeSql(ds, checkTableFunction.dropPrimaryKey(dbName, tableName));
            log.info("drop primary key success,table:{},columns:{}", tableName, indexInDb.getColumnNames());
        }
        executeSql(ds, checkTableFunction.createPrimaryKey(dbName, tableName, tableBeanMeta.getPrimaryKeyFields().toArray(new String[0])));
        log.info("Create primary key for TableBeanMeta:{} ,columns:{}", tableName, tableBeanMeta.getPrimaryKeyFields());
    }

    private void createIndex(DataSource ds, String dbName, String tableName, Index index, String indexName)
    {
        String sql = checkTableFunction.translateCreateIndex(dbName, tableName, indexName, index.type(), index.method(), index.fields());
        executeSql(ds, sql);
        log.info("create index: {} for table:{} in db:{} success", index.name(), tableName, dbName);
    }

    private void dropIndex(DataSource ds, String dbName, String tableName, String indexName)
    {
        executeSql(ds, checkTableFunction.translateDropIndex(dbName, tableName, indexName));
        log.info("drop index: {} for table:{} in db:{} success", indexName, tableName, dbName);
    }

    private boolean indexInDbEqualsTableIndex(IndexInDb indexInDb, Index tableIndex)
    {
        List<String> dbIndexColumnsList = Arrays.stream(tableIndex.fields()).map(String::toLowerCase).collect(Collectors.toList());
        List<String> expectIndexColumnList = indexInDb.getColumnNames().stream().map(String::toLowerCase).collect(Collectors.toList());
        return expectIndexColumnList.equals(dbIndexColumnsList);
    }

    private IndexInDb getIndexInDb(DataSource ds, String dbName, String tableName, String indexName)
    {
        IndexInDb indexInDb = new IndexInDb(indexName);
        String sql = checkTableFunction.translateGetIndex(dbName, tableName, indexName);
        queryListWithCallback(ds, sql, resultSet ->
        {
            indexInDb.getColumnNames().add(resultSet.getString("COLUMN_NAME"));
            indexInDb.setUnique(!resultSet.getBoolean("NON_UNIQUE"));
        });
        return indexInDb;
    }

    private Set<String> getAllIndexNames(DataSource ds, String dbName, String tableName)
    {
        String sql = checkTableFunction.translateGetAllIndexName(dbName, tableName);
        return new HashSet<>(queryList(ds, sql, rs -> rs.getString(1)));
    }

    private void checkColumns(DataSource ds, String dbName, TableBeanMeta tableBeanMeta, String tableName)
    {
        String sql = checkTableFunction.translateGetAllColumns(dbName, tableName);
        List<ColumnInDb> columnInDbs = queryList(ds, sql, resultSet ->
        {
            ColumnInDb columnInDb = new ColumnInDb();
            columnInDb.setColumnName(resultSet.getString("COLUMN_NAME"));
            columnInDb.setDataType(resultSet.getString("DATA_TYPE"));
            columnInDb.setCharacterMaximumLength(resultSet.getLong("CHARACTER_MAXIMUM_LENGTH"));
            columnInDb.setCharacterSetName(resultSet.getString("CHARACTER_SET_NAME"));
            columnInDb.setCollationName(resultSet.getString("COLLATION_NAME"));
            return columnInDb;
        });
        Map<String, ColumnInDb> columnInDbMap = columnInDbs.stream().collect(Collectors.toMap(ColumnInDb::getColumnName, v -> v));
        for (TableColumn tableColumn : tableBeanMeta.getNameAndColumn().values())
        {
            checkOneColumn(ds, tableColumn, columnInDbMap, dbName, tableName);
        }
    }

    private void checkOneColumn(DataSource ds, TableColumn tableColumn, Map<String, ColumnInDb> columnInDbMap, String dbName, String tableName)
    {
        ColumnInDb columnInDb = columnInDbMap.get(tableColumn.getName());
        if (columnInDb == null)
        {
            executeSql(ds, checkTableFunction.translateAddColumn(tableName, tableColumn));
            log.info("add column: {} for table: {} in db: {} success", tableColumn.getName(), tableName, dbName);
        } else if (!columnInDbEqualsTableColumn(columnInDb, tableColumn))
        {
            log.error("column {} in table {} type changed in db: {}, oldType:{},newType:{} ",
                tableColumn.getName(), tableName, dbName, columnInDb.getDataType(), tableColumn.getType());
            throw new RuntimeException(String.format("column %s in table %s type changed in db: %s, oldType:%s,newType:%s ",
                tableColumn.getName(), tableName, dbName, columnInDb.getDataType(), tableColumn.getType()));
//            executeSql(ds, checkTableFunction.translateChangeColumn(tableName, tableColumn, columnInDb.getColumnName()));
//            log.info("change column {} for table {} in db: {} success,oldType:{},newType:{} ",
//                tableColumn.getName(), tableName, dbName, columnInDb.getDataType(), tableColumn.getType());
        }
    }

    private boolean columnInDbEqualsTableColumn(ColumnInDb columnInDb, TableColumn tableColumn)
    {
        //String类型需要比对长度,字符集,校对规则
        if (tableColumn.getType().isStringType())
        {
            if (tableColumn.getAttr() != null && tableColumn.getAttr().length() != 0
                && tableColumn.getAttr().length() != columnInDb.getCharacterMaximumLength())
            {
                return false;
            }
            //判定下collate
            if (tableColumn.getAttr() != null
                && StringUtils.isNotBlank(tableColumn.getAttr().collate())
                && !columnInDb.getCollationName().equalsIgnoreCase(tableColumn.getAttr().collate()))
            {
                return false;
            }

            if (tableColumn.getAttr() != null
                && StringUtils.isNotBlank(tableColumn.getAttr().characterSet()) && columnInDb.getCharacterSetName() != null
                && !columnInDb.getCharacterSetName().equalsIgnoreCase(tableColumn.getAttr().characterSet()))
            {
                return false;
            }
        }
        return columnInDb.getColumnName().equalsIgnoreCase(tableColumn.getName())
            && columnInDb.getDataType().equalsIgnoreCase(tableColumn.getType().name());
    }

    private boolean hasTable(DataSource ds, String dbName, String tableName)
    {
        String sql = checkTableFunction.translateHasTable(dbName, tableName);
        return JdbcUtil.queryObject(ds, sql, rs -> rs.getInt(1) > 0).orElse(false);
    }

    private String getDbName(DataSource dataSource)
    {
        return queryObject(dataSource, "select database()", resultSet -> resultSet.getString(1)).get();
    }
}
