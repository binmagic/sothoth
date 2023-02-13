package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.test.ocean.table.IntIntTable;
import sothoth.test.ocean.table.IntLongTable;
import sothoth.test.ocean.table.IntStrTable;
import sothoth.test.ocean.table.LongIntTable;
import sothoth.test.ocean.table.LongLongTable;
import sothoth.test.ocean.table.LongStrTable;
import sothoth.test.ocean.table.StrIntTable;
import sothoth.test.ocean.table.StrLongTable;
import sothoth.test.ocean.table.StrStrTable;

/**
 * 测试Table的内容不是Bean的表
 */
public class ValueTableTest extends AbstractOceanTest
{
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
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
        IntLongTable.getTable().invalidateCache(recordId);
        long value = IntLongTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }

    @Test
    public void testIntStrTable()
    {
        int recordId = 1;
        String expectValue = "value";
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return IntStrTable.add(recordId, expectValue);
            }
        }.call();
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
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
        Ocean.getInstance().flush();
        StrStrTable.getTable().invalidateCache(recordId);
        String value = StrStrTable.getNoLock(recordId);
        Assert.assertEquals(expectValue, value);
    }
}
