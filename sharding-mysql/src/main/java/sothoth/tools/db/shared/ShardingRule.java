package sothoth.tools.db.shared;

import org.apache.shardingsphere.api.sharding.ShardingAlgorithm;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.function.IntSupplier;

/**
 * Created by admin on 2019/5/20.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ShardingRule
{
    /**
     * 分表键
     *
     * @return
     */
    String shardingTableKey() default "";

    /**
     * 分库键
     *
     * @return
     */
    String shardingDBKey() default "";

    /**
     * 预创建表
     *
     * @return
     */
    int shardingTableCount() default 1;

    Class<? extends IntSupplier> shardingTableCountSupplier() default NullShardingTableCountSupplier.class;

    Class<? extends ShardingAlgorithm> shardingTableAlgorithm() default NullShardingAlgorithm.class;

    String[] shardingTableAlgorithmConstructParam() default {};

    Class<? extends ShardingAlgorithm> shardingDBAlgorithm() default NullShardingAlgorithm.class;

    String[] shardingDBAlgorithmConstructParam() default {};
}
