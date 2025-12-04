package sothoth.tools.db.shard;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ShardingTable
{
    ShardingStrategy databaseShardingStrategy();

    ShardingStrategy tableShardingStrategy();

    boolean readWriteSplit() default false;//是否读写分离
}
