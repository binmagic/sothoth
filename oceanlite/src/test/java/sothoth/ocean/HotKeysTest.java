package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbOceanDb;
import sothoth.ocean.tablemodel.FileTable;
import sothoth.ocean.tablemodel.MongodbBeanTable;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.ocean.table.IntIntFileTable;

import java.util.Arrays;
import java.util.List;

/**
 * 测试热数据加载
 */
public class HotKeysTest extends AbstractOceanTest
{

    @Test
    public void testFileTableFlushAndLoadHotKeys()
    {
        final List<Integer> hotKeys = Arrays.asList(1, 2, 3);
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                hotKeys.forEach(key -> IntIntFileTable.put(key, 0));
                return true;
            }
        }.call();

        FileTable<?, ?> table = (FileTable<?, ?>)IntIntFileTable.getTable();
        table.flushHotKeys();
        table.loadHotKeys();

    }


    @Test
    public void testMongodbTableFlushAndLoadHotKeys() throws Exception
    {
        List<String> accounts = Arrays.asList("aa", "bb", "cc", "dd");
        accounts.parallelStream().forEach(AccountMongodbTable::getNoLock);
        String tableName = AccountMongodbTable.getTable().getName();

        ((MongodbBeanTable<?, ?>)AccountMongodbTable.getTable()).flushHotKeys();
        MongodbOceanDb mongodbOceanDb = (MongodbOceanDb)OceanDb.getIns(OceanDbEnum.MONGODB);
        List<Object> hotKeys = mongodbOceanDb.loadHotKeys(tableName);

        Assert.assertTrue(hotKeys.containsAll(accounts));

    }

}