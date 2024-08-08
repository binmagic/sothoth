package sothoth.ocean;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.db.Mongodb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbClusterOceanDb;
import sothoth.test.ocean.table.IntIntTable;
import sothoth.test.ocean.table.IntLongTable;
import sothoth.test.ocean.table.IntStrTable;
import sothoth.test.ocean.table.LongIntTable;
import sothoth.test.ocean.table.LongLongTable;
import sothoth.test.ocean.table.LongStrTable;
import sothoth.test.ocean.table.StrIntTable;
import sothoth.test.ocean.table.StrLongTable;
import sothoth.test.ocean.table.StrStrTable;

import java.util.Map;

/**
 * 测试Table的内容不是Bean的表
 */
public class ValueTableTest extends AbstractOceanTest
{
    private Ocean ocean;

    @Before
    public void init()
    {
        this.ocean = Ocean.getInstance();
    }

    @Test
    public void testIntIntTable()
    {
        int recordId = 1;
        int expectValue = 2;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return IntIntTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        IntIntTable.getTable().invalidateCache(recordId);
        int value = IntIntTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testIntLongTable()
    {
        int recordId = 1;
        long expectValue = 2;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return IntLongTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        IntLongTable.getTable().invalidateCache(recordId);
        long value = IntLongTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testIntStrTable()
    {
        int recordId = 1;
        String expectValue = "value";
        new AddIntStrTableProcedure(recordId, expectValue).call();
        this.ocean.flushInExecutor();
        IntStrTable.getTable().invalidateCache(recordId);
        String value = IntStrTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testLongIntTable()
    {
        long recordId = 1;
        int expectValue = 2;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return LongIntTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        LongIntTable.getTable().invalidateCache(recordId);
        int value = LongIntTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testLongLongTable()
    {
        long recordId = 1;
        long expectValue = 2;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return LongLongTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        LongLongTable.getTable().invalidateCache(recordId);
        long value = LongLongTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testLongStrTable()
    {
        long recordId = 1;
        String expectValue = "value";
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return LongStrTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        LongStrTable.getTable().invalidateCache(recordId);
        String value = LongStrTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testStrIntTable()
    {
        String recordId = "rid";
        int expectValue = 2;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return StrIntTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        StrIntTable.getTable().invalidateCache(recordId);
        int value = StrIntTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testStrLongTable()
    {
        String recordId = "rid";
        long expectValue = 2;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return StrLongTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        StrLongTable.getTable().invalidateCache(recordId);
        long value = StrLongTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testStrStrTable()
    {
        String recordId = "rid";
        String expectValue = "value";
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return StrStrTable.add(recordId, expectValue);
            }
        }.call();
        this.ocean.flushInExecutor();
        StrStrTable.getTable().invalidateCache(recordId);
        String value = StrStrTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    /**
     * 从Mongodb里查询全部String类型文档的演示。
     */
    @Test
    public void testFindAllString()
    {
        Mongodb mongodb = (Mongodb)Ocean.getInstance().getOceanDb();
        String tableName = IntStrTable.getTable().getName();
        Map<Integer, String> valueMap = mongodb.findAllPrimitiveNoLock(tableName, Integer.class, String.class);
        valueMap.keySet().forEach(key -> new DeleteIntStrTableProcedure(key).call());

        int recordId1 = 1;
        String expectValue1 = "value_1";
        new AddIntStrTableProcedure(recordId1, expectValue1).call();
        int recordId2 = 2;
        String expectValue2 = "value_2";
        new AddIntStrTableProcedure(recordId2, expectValue2).call();
        this.ocean.flushInExecutor();

        valueMap = mongodb.findAllPrimitiveNoLock(tableName, Integer.class, String.class);
        Assert.assertEquals(2, valueMap.size());
        Assert.assertEquals(valueMap.get(recordId1), expectValue1);
        Assert.assertEquals(valueMap.get(recordId2), expectValue2);
    }

    private static class AddIntStrTableProcedure extends Procedure
    {
        int key;
        String value;

        AddIntStrTableProcedure(int key, String value)
        {
            this.key = key;
            this.value = value;
        }

        @Override
        protected boolean process() throws Exception
        {
            return IntStrTable.add(key, value);
        }
    }

    private static class DeleteIntStrTableProcedure extends Procedure
    {
        int key;

        DeleteIntStrTableProcedure(int key)
        {
            this.key = key;
        }

        @Override
        protected boolean process() throws Exception
        {
            IntStrTable.del(key);
            return true;
        }
    }
}
