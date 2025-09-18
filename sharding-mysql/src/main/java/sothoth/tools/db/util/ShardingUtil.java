package sothoth.tools.db.util;

import sothoth.tools.db.TableBeanMeta;
import sothoth.tools.db.shard.ShardingTable;

public class ShardingUtil
{
    private static final String DATASOURCE_PREFIX = "db";

    /**
     * 根据注解数据拼接字符串actualDataNodes: db$->{0..1}.role_$->{0..1}。对应application.yml中的actual-data-nodes
     *
     * @return actualDataNodes
     */
    public static String getActualDataNodes(TableBeanMeta tableBeanMeta)
    {
        ShardingTable shardingTable = tableBeanMeta.getShardingTable();
        int dbCount = shardingTable.databaseShardingStrategy().shardingCount();
        int tableCount = shardingTable.tableShardingStrategy().shardingCount();
        return String.format("%s$->{%d..%d}.%s_$->{%d..%d}", DATASOURCE_PREFIX, 0, dbCount - 1, tableBeanMeta.getTableName(), 0, tableCount - 1);
    }

    public static boolean checkDatasourceNamePrefix(String datasourceName)
    {
        return datasourceName.startsWith(DATASOURCE_PREFIX);
    }
}
