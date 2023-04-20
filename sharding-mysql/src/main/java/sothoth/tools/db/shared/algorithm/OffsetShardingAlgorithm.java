package sothoth.tools.db.shared.algorithm;

import org.apache.shardingsphere.api.sharding.ShardingAlgorithm;

public abstract class OffsetShardingAlgorithm implements ShardingAlgorithm
{
    private int offSet = 0;

    public OffsetShardingAlgorithm()
    {
    }

    public OffsetShardingAlgorithm(int offset)
    {
        this.offSet = offset;
    }

    public int getOffSet()
    {
        return offSet;
    }

    public void setOffSet(int offSet)
    {
        this.offSet = offSet;
    }
}
