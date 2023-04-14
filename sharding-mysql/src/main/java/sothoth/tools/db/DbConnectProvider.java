package sothoth.tools.db;

import org.apache.shardingsphere.api.config.sharding.ShardingRuleConfiguration;
import org.apache.shardingsphere.api.config.sharding.TableRuleConfiguration;
import org.apache.shardingsphere.shardingjdbc.api.ShardingDataSourceFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.tools.db.model.ModelMeta;
import sothoth.tools.db.model.ModelMetaMapper;
import sothoth.tools.db.shared.ShardingUtil;
import sothoth.tools.db.shared.SharedConfig;
import sothoth.tools.db.tools.StringUtils;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 数据库提供者管理器 Created by admin on 2018/12/10.
 */
public final class DbConnectProvider
{
    private static final Logger LOGGER = LoggerFactory.getLogger(DbConnectProvider.class);

    private final Map<String, DbProvider> providers = new HashMap<>();

    private String providerLogicName = null;

    private String defaultProviderName = null;

    private DataSource dataSource;

    private AtomicBoolean init = new AtomicBoolean(false);

    private Properties globalShardingConfig = new Properties();

    public DbConnectProvider()
    {

    }

    public DbConnectProvider(DbProvider... providers)
    {
        for (DbProvider provider : providers)
        {
            addProvider(provider);
        }
    }

    public Properties getGlobalShardingConfig()
    {
        return globalShardingConfig;
    }

    public void setGlobalShardingConfig(Properties globalShardingConfig)
    {
        this.globalShardingConfig = globalShardingConfig;
    }

    public void addProvider(DbProvider provider)
    {

        if (init.get())
        {
            throw new IllegalStateException("add provider not after init");
        }

        if (providers.containsKey(provider.getDbName()))
        {
            throw new IllegalArgumentException("provider" + provider.getDbName() + "duplication");
        }

        if (!provider.getDbName().matches(".*_[0-9]*"))
        {
            throw new IllegalArgumentException("provider name style must be xxx_[0-9]*");
        }

        String logicName = provider.getDbName().substring(0, provider.getDbName().lastIndexOf("_"));

        if (providerLogicName == null)
        {
            providerLogicName = logicName;
        }
        else if (!providerLogicName.equals(logicName))
        {
            throw new IllegalArgumentException("provider logic name must be identical");
        }

        this.providers.put(provider.getDbName(), provider);
    }

    public String getProviderLogicName()
    {
        return providerLogicName;
    }

    public String getDefaultProviderName()
    {
        if (!StringUtils.isBlank(defaultProviderName))
        {
            return defaultProviderName;
        }
        return getFristProviderName();
    }

    public void setDefaultProviderName(String defaultProviderName)
    {
        this.defaultProviderName = defaultProviderName;
    }

    public DbProvider getProviderByName(String name)
    {
        return providers.get(name);
    }

    public List<String> getProviderNames()
    {
        List<String> providerNames = new ArrayList<>(providers.keySet());
        Collections.sort(providerNames);
        return providerNames;
    }

    public DataSource getDataSource()
    {
        return dataSource;
    }

    public void init()
    {
        try
        {

            ShardingRuleConfiguration shardingRuleConfiguration = new ShardingRuleConfiguration();

            Collection<ModelMeta> metas = ModelMetaMapper.getAllModelMeta();

            for (ModelMeta meta : metas)
            {
                SharedConfig config = meta.getSharedConfig();

                TableRuleConfiguration tableRuleConfiguration = ShardingUtil.generatorTableRuleConfiguration(this, meta);

                shardingRuleConfiguration.getTableRuleConfigs().add(tableRuleConfiguration);

                for (DbProvider provider : providers.values())
                {
                    if (config.getTableCount() == 1)
                    {
                        ModelMetaMapper.checkTableMeta(provider, meta, meta.getTableName());
                    }
                    else
                    {
                        for (int i = 0; i < config.getTableCount(); i++)
                        {
                            ModelMetaMapper.checkTableMeta(provider, meta, meta.getTableName() + "_" + i);
                        }
                    }
                }
            }

            Map<String, Object> configMap = new HashMap<>();

            dataSource = ShardingDataSourceFactory.createDataSource(getAllProviderDataSource(), shardingRuleConfiguration, globalShardingConfig);
        }
        catch (Exception e)
        {
            throw new IllegalStateException(e);
        }
    }

    public Map<String, DataSource> getAllProviderDataSource()
    {
        Map<String, DataSource> dataSourceMap = new HashMap<>();

        for (Map.Entry<String, DbProvider> providerEntry : providers.entrySet())
        {
            dataSourceMap.put(providerEntry.getKey(), providerEntry.getValue().getDataSource());
        }

        return dataSourceMap;
    }

    public List<DbProvider> getAllProvider()
    {
        return new ArrayList<>(providers.values());
    }

    public DbProvider getFristProvider()
    {
        return getProviderByName(getFristProviderName());
    }

    public String getFristProviderName()
    {
        return getProviderNames().stream().findFirst().orElse(null);
    }

    public int getProviderCount()
    {
        return providers.size();
    }
}
