package sothoth.ocean;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.test.ocean.bean.CellBox;
import sothoth.test.ocean.table.CellMongodbTable;
import sothoth.test.procedure.mongodb.AddCellProcedure;

/**
 * 测试缓存
 */
public class CacheTest extends AbstractOceanTest
{
    private static final Long ID = 100L;

    /**
     * 确保测试数据已经存在
     */
    @Before
    public void init()
    {
        CellBox value = CellMongodbTable.getNoLock(ID);
        if (value == null)
        {
            new AddCellProcedure(ID).call();
        }
    }

    /**
     * 多次查询时读取的是缓存内的同一对象
     */
    @Test
    public void testSameInCache()
    {
        CellBox value1 = CellMongodbTable.getNoLock(ID);
        CellBox value2 = CellMongodbTable.getNoLock(ID);
        Assert.assertSame(value1, value2);
    }

    /**
     * 加锁的查询必须在事务里执行
     */
    @Test
    public void testSameInCacheWithProcedure()
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                CellBox value1 = CellMongodbTable.get(ID);
                CellBox value2 = CellMongodbTable.get(ID);
                Assert.assertSame(value1, value2);
                return true;
            }
        }.call();
    }

    /**
     * 清除缓存再次读取，得到的结果就不一样了
     */
    @Test
    public void testNotSameInCache()
    {
        CellBox value1 = CellMongodbTable.getNoLock(ID);
        CellMongodbTable.getTable().invalidateCache(ID);
        CellBox value2 = CellMongodbTable.getNoLock(ID);
        Assert.assertNotSame(value1, value2);
    }
}
