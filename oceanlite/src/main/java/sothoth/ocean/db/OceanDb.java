package sothoth.ocean.db;

import meta.common.io.Octets;
import sothoth.ocean.base.Conf;

import java.io.IOException;
import java.util.concurrent.ScheduledExecutorService;

// TODO： 这个的设计目的是啥，这个相关的好像是不需要的， 看看应用层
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

