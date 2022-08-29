package sothoth.ocean.db;

import meta.common.io.Octets;
import sothoth.ocean.base.Conf;

import java.io.IOException;

// TODO： 这个的设计目的是啥，这个相关的好像是不需要的， 看看应用层
public interface OceanDb
{
    static OceanDb getIns()
    {
        return getIns(OceanDbEnum.FILE);
    }

    static OceanDb getIns(OceanDbEnum oceanDbEnum)
    {
        return oceanDbEnum.oceanDb;
    }

    void init(Conf conf) throws Exception;

    void start() throws Exception;

    void shutdown() throws Exception;

    boolean getRecordStatus();

    long getNextKey(int id) throws Exception;

    void setNextKey(int id, long flushingNextKey) throws Exception;

    Octets find(int id, Octets marshalKey);

    <K, V> V find(String name, String keyName, K key, Class<V> clazz);

    void put(int id, Octets marshalKey, Octets marshalValue) throws IOException;

    <V> void put(String name, V value, Class<V> clazz);

    void remove(int id, Octets marshalKey) throws IOException;

    boolean transform(String arg) throws Exception;

    boolean checkNeedTransform() throws Exception;

    boolean isSupportBackup();

    void checkAndBackup();

    void flush(boolean stop);
}

