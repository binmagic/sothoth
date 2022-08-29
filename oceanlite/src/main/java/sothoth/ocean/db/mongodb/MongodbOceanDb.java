package sothoth.ocean.db.mongodb;

import meta.common.io.Octets;
import sothoth.ocean.base.Conf;
import sothoth.ocean.db.OceanDb;

public class MongodbOceanDb implements OceanDb
{
    @Override
    public void init(Conf conf) throws Exception
    {

    }

    @Override
    public void start() throws Exception
    {

    }

    @Override
    public void shutdown() throws Exception
    {

    }

    @Override
    public boolean getRecordStatus()
    {
        return false;
    }

    @Override
    public long getNextKey(int id) throws Exception
    {
        return 0;
    }

    @Override
    public void setNextKey(int id, long flushingNextKey) throws Exception
    {

    }

    @Override
    public Octets find(int id, Octets marshalKey)
    {
        return null;
    }

    @Override
    public void put(int id, Octets marshalKey, Octets marshalValue)
    {

    }

    @Override
    public void remove(int id, Octets marshalKey)
    {

    }

    @Override
    public boolean transform(String arg) throws Exception
    {
        return false;
    }

    @Override
    public boolean checkNeedTransform() throws Exception
    {
        return false;
    }

    @Override
    public boolean isSupportBackup()
    {
        return false;
    }

    @Override
    public void checkAndBackup()
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void flush(boolean stop)
    {

    }
}
