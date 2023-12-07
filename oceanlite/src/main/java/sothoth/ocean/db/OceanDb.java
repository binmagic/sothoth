package sothoth.ocean.db;

import sothoth.ocean.base.Conf;
import sothoth.ocean.tablemodel.OceanTable;
import sothoth.ocean.tablemodel.Table;

import java.util.concurrent.ScheduledExecutorService;

public interface OceanDb
{
    static OceanDb getIns(OceanDbEnum oceanDbEnum)
    {
        return oceanDbEnum.oceanDb;
    }

    void init(Conf conf) throws Exception;

    void start(ScheduledExecutorService executorService);

    void shutdown() throws Exception;

    /**
     * 是否打印记录的相关缓存信息
     */
    boolean getRecordStatus();

    /**
     * 获取下一个主键值
     * @param tableId 哪一张表
     * @return 新的主键值
     */
    long getNextKey(int tableId);

    /**
     * 设置下一个主键值
     * @param tableId 哪一张表
     * @param flushingNextKey 新的主键值
     */
    void setNextKey(int tableId, long flushingNextKey) throws Exception;

    /**
     * 数据库是否可用
     */
    boolean isUnAvailable();

    /**
     * 数据存盘持久化
     * @param stop true为表示停机时调用存盘
     */
    void flush(boolean stop);

    void afterFlush();

    <K, V> Table<K, V> createTable(int id, String name, String lockName, int localCacheSize, OceanTable<K, V> oceanTable, boolean isDoubleKeysTable);

    default void beforeFlush()
    {

    }

}

