package sothoth.tools.db.shard;

import org.apache.shardingsphere.sharding.spi.ShardingAlgorithm;

public @interface ShardingStrategy
{
    String shardingColumns();//分片字段,如果是多个则用逗号隔开

    int shardingCount() default 1;

    Class<? extends ShardingAlgorithm> shardingAlgorithmClass();

    String[] properties() default {};//算法属性键值对
}
