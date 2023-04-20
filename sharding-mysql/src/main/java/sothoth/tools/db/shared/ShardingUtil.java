package sothoth.tools.db.shared;

import org.apache.shardingsphere.api.config.sharding.TableRuleConfiguration;
import org.apache.shardingsphere.api.config.sharding.strategy.ComplexShardingStrategyConfiguration;
import org.apache.shardingsphere.api.config.sharding.strategy.StandardShardingStrategyConfiguration;
import org.apache.shardingsphere.api.sharding.ShardingAlgorithm;
import org.apache.shardingsphere.api.sharding.complex.ComplexKeysShardingAlgorithm;
import org.apache.shardingsphere.api.sharding.standard.PreciseShardingAlgorithm;
import sothoth.tools.db.DbConnectProvider;
import sothoth.tools.db.model.ModelMeta;
import sothoth.tools.db.tools.ClassInfo;
import sothoth.tools.db.tools.StringUtils;

import java.util.function.IntSupplier;

/**
 * Created by admin on 2019/5/17.
 */
public class ShardingUtil
{
    public static TableRuleConfiguration generatorTableRuleConfiguration(DbConnectProvider dbConnectProvider, ModelMeta meta)
    {
        SharedConfig sharedConfig = meta.getSharedConfig();
        boolean canSharedDataBase = false;
        boolean canSharedTable = false;

        if (!StringUtils.isBlank(sharedConfig.getShardingDbColumn()) && dbConnectProvider.getProviderCount() > 1)
        {
            canSharedDataBase = true;
        }

        if (!StringUtils.isBlank(sharedConfig.getShardingTableColumn()) && sharedConfig.getTableCount() > 1)
        {
            canSharedTable = true;
        }

        String logicDataSourceName = dbConnectProvider.getProviderLogicName();
        String logicTableName = meta.getTableName();
        int dbCount = dbConnectProvider.getProviderCount();
        int tableCount = sharedConfig.getTableCount();

        String actualDataNodes = "";

        if (canSharedDataBase && canSharedTable)
        {
            actualDataNodes = logicDataSourceName + "_${0.." + (dbCount - 1) + "}." + logicTableName + "_${0.." + (tableCount - 1) + "}";
        }
        else if (canSharedDataBase)
        {
            actualDataNodes = logicDataSourceName + "_${0.." + (dbCount - 1) + "}." + logicTableName;
        }
        else if (canSharedTable)
        {
            actualDataNodes = logicDataSourceName + "_${0}." + logicTableName + "_${0.." + (tableCount - 1) + "}";
        }
        else
        {
            actualDataNodes = dbConnectProvider.getDefaultProviderName() + "." + logicTableName;
        }

        TableRuleConfiguration tableRuleConfiguration = new TableRuleConfiguration(meta.getTableName(),actualDataNodes);

        if (canSharedDataBase)
        {
            if (ComplexKeysShardingAlgorithm.class.isAssignableFrom(sharedConfig.getDbAlgorithm().getClass()))
            {
                tableRuleConfiguration.setDatabaseShardingStrategyConfig(new ComplexShardingStrategyConfiguration(sharedConfig.getShardingDbColumn(),
                        (ComplexKeysShardingAlgorithm)sharedConfig.getDbAlgorithm()));
            }
            else if (PreciseShardingAlgorithm.class.isAssignableFrom(sharedConfig.getDbAlgorithm().getClass()))
            {
                tableRuleConfiguration.setDatabaseShardingStrategyConfig(
                        new StandardShardingStrategyConfiguration(sharedConfig.getShardingDbColumn(), (PreciseShardingAlgorithm)sharedConfig.getDbAlgorithm()));
            }
            else
            {
                throw new IllegalArgumentException("not support algorithm " + sharedConfig.getDbAlgorithm().getClass().getName());
            }
        }
        if (canSharedTable)
        {
            if (ComplexKeysShardingAlgorithm.class.isAssignableFrom(sharedConfig.getTableAlgorithm().getClass()))
            {
                tableRuleConfiguration.setTableShardingStrategyConfig(new ComplexShardingStrategyConfiguration(sharedConfig.getShardingTableColumn(),
                        (ComplexKeysShardingAlgorithm)sharedConfig.getTableAlgorithm()));
            }
            else if (PreciseShardingAlgorithm.class.isAssignableFrom(sharedConfig.getTableAlgorithm().getClass()))
            {
                tableRuleConfiguration.setTableShardingStrategyConfig(new StandardShardingStrategyConfiguration(sharedConfig.getShardingTableColumn(),
                        (PreciseShardingAlgorithm)sharedConfig.getTableAlgorithm()));
            }
            else
            {
                throw new IllegalArgumentException("not support algorithm " + sharedConfig.getTableAlgorithm().getClass().getName());
            }
        }

        return tableRuleConfiguration;
    }

    public static int getTableCount(ShardingRule sharding)
    {

        Class<? extends IntSupplier> clazz = sharding.shardingTableCountSupplier();

        if (NullShardingTableCountSupplier.class.isAssignableFrom(clazz))
        {
            return sharding.shardingTableCount();
        }
        ClassInfo shardingTableCountClassInfo = ClassInfo.from(clazz);

        IntSupplier supplier = (IntSupplier)shardingTableCountClassInfo.newInstance();

        if (supplier == null)
        {
            return sharding.shardingTableCount();
        }

        return supplier.getAsInt();
    }

    public static ShardingAlgorithm getShardingTableAlgorithm(ShardingRule sharding)
    {
        Class<? extends ShardingAlgorithm> clazz = sharding.shardingTableAlgorithm();

        ClassInfo classInfo = ClassInfo.from(clazz);

        Object[] params = sharding.shardingTableAlgorithmConstructParam();

        return (ShardingAlgorithm)classInfo.newInstance(params);
    }

    public static ShardingAlgorithm getShardingDBAlgorithm(ShardingRule sharding)
    {
        Class<? extends ShardingAlgorithm> clazz = sharding.shardingDBAlgorithm();

        ClassInfo classInfo = ClassInfo.from(clazz);

        Object[] params = sharding.shardingDBAlgorithmConstructParam();

        return (ShardingAlgorithm)classInfo.newInstance(params);
    }

}
