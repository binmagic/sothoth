package sothoth.tools.db.util;

import sothoth.tools.db.TableBeanMeta;
import sothoth.tools.db.shard.ShardingTable;

public class ShardingUtil
{
    private static final String DATASOURCE_PREFIX = "master-db";
    public static final String DATASOURCE_READ_WRITE_SPLIT_PREFIX = "readwrite-db";

    /**
     * 根据注解数据拼接字符串actualDataNodes: db$->{0..1}.Role_$->{0..1}
     *
     * @param shardingTable ShardingTable
     * @return actualDataNodes String
     */
    public static String getActualDataNodes(TableBeanMeta tableBeanMeta,ShardingTable shardingTable)
    {
        int dbCount = shardingTable.databaseShardingStrategy().shardingCount();
        int tableCount = shardingTable.tableShardingStrategy().shardingCount();
        if (shardingTable.readWriteSplit())
        {
            return String.format("%s$->{%d..%d}.%s_$->{%d..%d}", DATASOURCE_READ_WRITE_SPLIT_PREFIX, 0, dbCount - 1, tableBeanMeta.getTableName(), 0, tableCount - 1);
        }
        else
        {
            return String.format("%s$->{%d..%d}.%s_$->{%d..%d}", DATASOURCE_PREFIX, 0, dbCount - 1, tableBeanMeta.getTableName(), 0, tableCount - 1);
        }
    }

    public static boolean checkDatasourceNamePrefix(String datasourceName)
    {
        return datasourceName.startsWith(DATASOURCE_PREFIX);
    }
}
