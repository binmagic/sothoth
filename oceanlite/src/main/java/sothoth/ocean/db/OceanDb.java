package sothoth.ocean.db;

import sothoth.ocean.base.Conf;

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

    boolean getRecordStatus();

    long getNextKey(int id) throws Exception;

    void setNextKey(int id, long flushingNextKey) throws Exception;

    boolean isUnAvailable();

    void flush(boolean stop);
}

