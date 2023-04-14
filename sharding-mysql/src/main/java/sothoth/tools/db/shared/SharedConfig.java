package sothoth.tools.db.shared;

import org.apache.shardingsphere.api.sharding.ShardingAlgorithm;
import org.apache.shardingsphere.api.sharding.standard.PreciseShardingAlgorithm;

/**
 * Created by admin on 2019/5/16.
 */

public class SharedConfig
{
    private int tableCount = 1;

    private String shardingTableColumn;

    private String shardingDbColumn;

    private ShardingAlgorithm dbAlgorithm;

    private ShardingAlgorithm tableAlgorithm;

    public ShardingAlgorithm getDbAlgorithm()
    {
        return dbAlgorithm;
    }

    public void setDbAlgorithm(PreciseShardingAlgorithm dbAlgorithm)
    {
        this.dbAlgorithm = dbAlgorithm;
    }

    public void setDbAlgorithm(ShardingAlgorithm dbAlgorithm)
    {
        this.dbAlgorithm = dbAlgorithm;
    }

    public String getShardingTableColumn()
    {
        return shardingTableColumn;
    }

    public void setShardingTableColumn(String shardingTableColumn)
    {
        this.shardingTableColumn = shardingTableColumn;
    }

    public String getShardingDbColumn()
    {
        return shardingDbColumn;
    }

    public void setShardingDbColumn(String shardingDbColumn)
    {
        this.shardingDbColumn = shardingDbColumn;
    }

    public ShardingAlgorithm getTableAlgorithm()
    {
        return tableAlgorithm;
    }

    public void setTableAlgorithm(ShardingAlgorithm tableAlgorithm)
    {
        this.tableAlgorithm = tableAlgorithm;
    }

    public int getTableCount()
    {
        return tableCount;
    }

    public void setTableCount(int tableCount)
    {
        this.tableCount = tableCount;
    }
}
