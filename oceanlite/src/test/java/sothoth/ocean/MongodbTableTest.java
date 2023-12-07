package sothoth.ocean;

import meta.common.io.Octets;
import meta.common.util.RandomUtils;
import meta.common.util.concurrent.ConcurrentHashSet;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbOceanDb;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.Cell;
import sothoth.test.ocean.bean.CellBox;
import sothoth.test.ocean.bean.ComplexTestBean;
import sothoth.test.ocean.bean.ItemBean;
import sothoth.test.ocean.bean.OctetsBean;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.ocean.table.CellMongodbTable;
import sothoth.test.ocean.table.ComplexMongodbTable;
import sothoth.test.ocean.table.OctetsTestTable;
import sothoth.test.ocean.table.TestMongodbTable;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 专门测试记录存储到Mongodb的情况
 */
public class MongodbTableTest extends AbstractOceanTest
{
    private Ocean ocean;

    @Before
    public void init()
    {
        this.ocean = Ocean.getInstance();
    }

    @Test
    public void testSaveMongodb()
    {
        float floatValue = 5.5f;
        int intValue = Integer.MIN_VALUE;
        long longValue = Long.MAX_VALUE;
        String strValue = "HelloWorld";

        final long recordId = ThreadLocalRandom.current().nextLong();
        ComplexTestBean bean = new ComplexTestBean();
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                ItemBean itemBean2 = new ItemBean();
                itemBean2.setConfigId(2);
                ItemBean itemBean3 = new ItemBean();
                itemBean3.setConfigId(3);
                ItemBean itemBean4 = new ItemBean();
                itemBean4.setConfigId(4);

                bean.setIntNumber(intValue);
                bean.setFloatNumber(floatValue);
                bean.setLongNumber(longValue);
                bean.setStrValue(strValue);

                bean.getIntList().add(intValue);
                bean.getStringList().add(strValue);
                bean.getIntMap().put(intValue, longValue);
                bean.getLongMap().put(longValue, strValue);
                bean.getStrMap().put(strValue, intValue);
                bean.getLongSet().add(longValue);
                bean.getStrSet().add(strValue);

                bean.getMainBean().setConfigId(1);
                bean.getMainBean().getProperties().add(strValue);
                bean.getBeanList().add(itemBean2);
                bean.getBeanSet().add(itemBean3);
                bean.getBeanMap().put(4, itemBean4);
                ComplexMongodbTable.add(recordId, bean);
                return true;
            }
        }.call();
        this.ocean.flushInExecutor();
        ComplexMongodbTable.getTable().invalidateCache(recordId);
        ComplexTestBean queryBean = ComplexMongodbTable.getNoLock(recordId);

        Assert.assertNotSame(bean, queryBean);
        Assert.assertEquals(intValue, queryBean.getIntNumber());
        Assert.assertEquals(longValue, queryBean.getLongNumber());
        Assert.assertEquals(strValue, queryBean.getStrValue());
        Assert.assertEquals(floatValue, queryBean.getFloatNumber(), 0.00001);
        Assert.assertEquals(intValue, (long)queryBean.getIntList().get(0));
        Assert.assertEquals(strValue, queryBean.getStringList().get(0));
        Assert.assertEquals(longValue, (long)queryBean.getIntMap().get(intValue));
        Assert.assertEquals(strValue, queryBean.getLongMap().get(longValue));
        Assert.assertEquals(intValue, (long)queryBean.getStrMap().get(strValue));
        Assert.assertTrue(queryBean.getLongSet().contains(longValue));
        Assert.assertTrue(queryBean.getStrSet().contains(strValue));
        Assert.assertEquals(1, queryBean.getMainBean().getConfigId());
        Assert.assertEquals(strValue, queryBean.getMainBean().getProperties().get(0));
        Assert.assertEquals(2, queryBean.getBeanList().get(0).getConfigId());
        Assert.assertFalse(queryBean.getBeanSet().isEmpty());
        Assert.assertEquals(4, queryBean.getBeanMap().get(4).getConfigId());
    }

    @Test
    public void testId()
    {
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                String key = new Random().nextInt(9999999) + "";
                AccountData teamInfo = AccountMongodbTable.get(key);
                if (teamInfo == null)
                {
                    AccountData value = new AccountData();
                    value.setId("sss");
                    AccountMongodbTable.add(key, value);
                }

                return true;
            }
        }.call();
    }

    @Test
    public void testModify()
    {
        long k1 = ThreadLocalRandom.current().nextLong();
        long k2 = k1 + 1;
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean v1 = new ComplexTestBean();
                ComplexMongodbTable.add(k1, v1);
                ComplexMongodbTable.add(k2, new ComplexTestBean());

                v1.setIntNumber(1);
                v1.setFloatNumber(1.1f);
                v1.setLongNumber(1);
                v1.setStrValue("val");

                v1.getMainBean().setConfigId(1);

                v1.getIntList().add(1);

                ItemBean e1 = new ItemBean();
                e1.setConfigId(1);
                v1.getBeanList().add(e1);

                v1.getLongSet().add(1L);
                v1.getStrSet().add("val");

                v1.getIntMap().put(1, 1L);
                v1.getLongMap().put(1L, "val");
                v1.getStrMap().put("val", 1);

                ItemBean itemBean = new ItemBean();
                itemBean.setConfigId(1);
                v1.getBeanMap().put(1, itemBean);
                return true;
            }
        }.call();
        this.ocean.flushInExecutor();

        ComplexMongodbTable.getTable().invalidateCache(k1);
        ComplexMongodbTable.getTable().invalidateCache(k2);

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean complexTestBean1 = ComplexMongodbTable.get(k1);
                ComplexMongodbTable.get(k2).modify(complexTestBean1.marshal(new Octets()));
                return true;
            }
        }.call();

        this.ocean.flushInExecutor();

        ComplexMongodbTable.getTable().invalidateCache(k1);
        ComplexMongodbTable.getTable().invalidateCache(k2);

        ComplexTestBean bean1 = ComplexMongodbTable.getNoLock(k1);
        ComplexTestBean bean2 = ComplexMongodbTable.getNoLock(k2);

        Assert.assertEquals(bean1.getIntNumber(), bean2.getIntNumber());
        Assert.assertEquals(bean1.getLongNumber(), bean2.getLongNumber());
        Assert.assertEquals(bean1.getStrValue(), bean2.getStrValue());

        Assert.assertEquals(bean1.getIntList(), bean2.getIntList());
        Assert.assertEquals(bean1.getBeanList().get(0).getConfigId(), bean2.getBeanList().get(0).getConfigId());

        Assert.assertTrue(bean1.getLongSet().containsAll(bean2.getLongSet()));
        Assert.assertTrue(bean1.getStrSet().containsAll(bean2.getStrSet()));

        Assert.assertEquals(bean1.getIntMap(), bean2.getIntMap());
        Assert.assertEquals(bean1.getLongMap(), bean2.getLongMap());
        Assert.assertEquals(bean1.getStrMap(), bean2.getStrMap());
        Assert.assertEquals(bean1.getBeanMap().get(1).getConfigId(), bean2.getBeanMap().get(1).getConfigId());

    }

    @Test
    public void testAddRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean = new TestBean();
        bean.setUserId(100);
        addBean(tableKey, bean);

        this.ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);
        TestBean result = TestMongodbTable.getNoLock(tableKey);

        Assert.assertNotNull(result);
        Assert.assertEquals(tableKey, result.getTableKey__());
        Assert.assertEquals(100, result.getUserId());
    }

    @Test
    public void testDuplicateKeysAndConcurrent() throws Exception
    {
        int min = 0;
        int max = 10000;
        int count = 100_000_0;
        for (int k = 0; k < count; k++)
        {
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    long randomKey = RandomUtils.random(min, max);

                    CellBox cellBox = CellMongodbTable.get(randomKey);
                    if (cellBox == null)
                    {
                        cellBox = new CellBox();
                        CellMongodbTable.add(randomKey, cellBox);
                    }
                    Cell cell = cellBox.getCellInfo().get(1);
                    if (cell == null)
                    {
                        cell = new Cell();
                        cellBox.getCellInfo().put(1, cell);
                    }
                    cell.setCellId(cell.getCellId() + 1);
                    return true;
                }
            }.submit();
        }
        Thread.sleep(3000);

        ocean.flushInExecutor();

        //        Thread.sleep(4000);

        AtomicLong sum = new AtomicLong(0);

        for (int i = min; i <= max; i++)
        {
            final long j = i;
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {

                    CellBox cellBox = CellMongodbTable.get(j);
                    while (true)
                    {
                        long l = sum.get();
                        if (sum.compareAndSet(l, cellBox.getCellInfo().getOrDefault(1, new Cell()).getCellId() + l))
                        {
                            break;
                        }
                    }
                    return true;
                }
            }.submit();
        }

        Thread.sleep(3000);

        Assert.assertEquals(count, sum.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean1 = new TestBean();
        bean1.setUserId(100);
        addBean(tableKey, bean1);
        this.ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        TestBean bean2 = TestMongodbTable.getNoLock(tableKey);
        bean2.setUserId(200);
        replaceBean(tableKey, bean2);
        this.ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        TestBean result = TestMongodbTable.getNoLock(tableKey);

        Assert.assertNotSame(bean1, bean2);
        Assert.assertNotSame(bean2, result);
        Assert.assertEquals(bean1.getTableKey__(), result.getTableKey__());
        Assert.assertEquals(bean2.getTableKey__(), result.getTableKey__());
        Assert.assertNotEquals(bean1.getUserId(), result.getUserId());
        Assert.assertEquals(bean2.getUserId(), result.getUserId());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecord02()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                TestBean bean1 = new TestBean();
                bean1.setUserId(100);
                addBean(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(bean1.getUserId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                TestBean bean2 = TestMongodbTable.get(tableKey);
                bean2.setUserId(200);
                replaceBean(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(bean2.getUserId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                TestBean result = TestMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                resultUserId.set(result.getUserId());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertNotEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(bean2UserId.get(), resultUserId.get());

        Assert.assertEquals(100, bean1UserId.get());
        Assert.assertEquals(200, resultUserId.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecordListBean()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanList().add(itemBean1);
                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = bean2.getBeanList().get(0);
                itemBean.setConfigId(200);
                ComplexMongodbTable.replace(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(itemBean.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                ItemBean itemBean = result.getBeanList().get(0);
                resultUserId.set(itemBean.getConfigId());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertNotEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(bean2UserId.get(), resultUserId.get());

        Assert.assertEquals(100, bean1UserId.get());
        Assert.assertEquals(200, resultUserId.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecordListBean02()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanList().add(itemBean1);
                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = new ItemBean();
                itemBean.setConfigId(200);
                bean2.getBeanList().add(itemBean);
                ComplexMongodbTable.replace(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(itemBean.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        AtomicLong resultUserId02 = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                ItemBean itemBean = result.getBeanList().get(0);
                resultUserId.set(itemBean.getConfigId());

                ItemBean itemBean2 = result.getBeanList().get(1);
                resultUserId02.set(itemBean2.getConfigId());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(bean1UserId.get(), 100);

        Assert.assertEquals(bean2UserId.get(), resultUserId02.get());
        Assert.assertEquals(bean2UserId.get(), 200);
        Assert.assertNotEquals(bean1UserId.get(), bean2UserId.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testUpdateRecordListBean()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();
        AtomicLong bean1Int = new AtomicLong();
        AtomicReference<String> bean1Str = new AtomicReference<>();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanList().add(itemBean1);

                bean1.setIntNumber(100);
                String aaa = "aaa";
                bean1.setStrValue(aaa);
                ComplexMongodbTable.add(tableKey, bean1);

                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                bean1Int.set(bean1.getIntNumber());
                bean1Str.set(bean1.getStrValue());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        AtomicLong bean2Int = new AtomicLong();
        AtomicReference<String> bean2Str = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = new ItemBean();
                itemBean.setConfigId(200);
                bean2.getBeanList().add(itemBean);

                bean2.setIntNumber(2000);
                bean2.setIntNumber(3000);
                bean2.setIntNumber(4000);

                String bbb = "bbb";
                String ccc = "ccc";
                String ddd = "ddd";
                bean2.setStrValue(bbb);
                bean2.setStrValue(ccc);
                bean2.setStrValue(ddd);

                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(itemBean.getConfigId());
                bean2Int.set(bean2.getIntNumber());
                bean2Str.set(bean2.getStrValue());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        AtomicLong resultUserId02 = new AtomicLong();
        AtomicLong resultInt = new AtomicLong();
        AtomicReference<String> resultStr = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                ItemBean itemBean = result.getBeanList().get(0);
                resultUserId.set(itemBean.getConfigId());

                ItemBean itemBean2 = result.getBeanList().get(1);
                resultUserId02.set(itemBean2.getConfigId());

                resultInt.set(result.getIntNumber());
                resultStr.set(result.getStrValue());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(100, resultUserId.get());

        Assert.assertEquals(bean2UserId.get(), resultUserId02.get());
        Assert.assertEquals(200, resultUserId02.get());
        Assert.assertNotEquals(bean1UserId.get(), bean2UserId.get());

        Assert.assertNotEquals(bean1Int.get(), resultInt.get());
        Assert.assertNotEquals(bean1Str.get(), resultStr.get());

        Assert.assertEquals(bean2Int.get(), resultInt.get());
        Assert.assertEquals(bean2Str.get(), resultStr.get());
        Assert.assertEquals(4000, resultInt.get());
        Assert.assertEquals("ddd", resultStr.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecordMapBean()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanMap().put(0, itemBean1);
                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = bean2.getBeanMap().get(0);
                itemBean.setConfigId(200);
                itemBean.setConfigId(300);
                itemBean.setConfigId(400);
                ComplexMongodbTable.replace(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(itemBean.getConfigId());

                bean2.setIntNumber(1000);
                bean2.setFloatNumber(1.111F);
                bean2.setIntNumber(2000);
                bean2.setFloatNumber(2.222F);
                bean2.setIntNumber(3000);
                bean2.setFloatNumber(3.3333333F);
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                ItemBean itemBean = result.getBeanMap().get(0);
                resultUserId.set(itemBean.getConfigId());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertNotEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(bean2UserId.get(), resultUserId.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecordMapBean02()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanMap().put(0, itemBean1);
                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = bean2.getBeanMap().get(0);
                itemBean.setConfigId(200);

                bean2.getBeanMap().remove(0);
                itemBean.setConfigId(300);

                bean2.getBeanMap().put(0, itemBean);
                itemBean.setConfigId(400);

                ComplexMongodbTable.replace(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(itemBean.getConfigId());

                bean2.setIntNumber(1000);
                bean2.setFloatNumber(1.111F);
                bean2.setIntNumber(2000);
                bean2.setFloatNumber(2.222F);
                bean2.setIntNumber(3000);
                bean2.setFloatNumber(3.3333333F);
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                ItemBean itemBean = result.getBeanMap().get(0);
                resultUserId.set(itemBean.getConfigId());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertNotEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(bean2UserId.get(), resultUserId.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testUpdateRecordMapBean()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanMap().put(0, itemBean1);
                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2UserId = new AtomicLong();
        AtomicLong bean2Int = new AtomicLong();
        AtomicReference<String> bean2Str = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = bean2.getBeanMap().get(0);
                itemBean.setConfigId(200);

                bean2.getBeanMap().remove(0);
                itemBean.setConfigId(300);

                bean2.getBeanMap().put(0, itemBean);
                itemBean.setConfigId(400);

                bean2Id.set(bean2.getTableKey__());
                bean2UserId.set(itemBean.getConfigId());

                bean2.setIntNumber(1000);
                bean2.setFloatNumber(1.111F);
                bean2.setStrValue("aaa");
                bean2.setIntNumber(2000);
                bean2.setFloatNumber(2.222F);
                bean2.setStrValue("bbb");
                bean2.setIntNumber(3000);
                bean2.setFloatNumber(3.3333333F);
                bean2.setStrValue("ccc");

                bean2Int.set(bean2.getIntNumber());
                bean2Str.set(bean2.getStrValue());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultUserId = new AtomicLong();
        AtomicLong resultInt = new AtomicLong();
        AtomicReference<String> resultStr = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                ItemBean itemBean = result.getBeanMap().get(0);
                resultUserId.set(itemBean.getConfigId());
                resultInt.set(result.getIntNumber());
                resultStr.set(result.getStrValue());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertNotEquals(bean1UserId.get(), resultUserId.get());
        Assert.assertEquals(bean2UserId.get(), resultUserId.get());
        Assert.assertEquals(bean2Int.get(), resultInt.get());
        Assert.assertEquals(bean2Str.get(), resultStr.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testUpdateRecordMapBeanClear()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        AtomicLong bean1UserId = new AtomicLong();
        AtomicInteger bean1MapSize = new AtomicInteger();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                ItemBean itemBean1 = new ItemBean();
                itemBean1.setConfigId(100);
                bean1.getBeanMap().put(0, itemBean1);

                ComplexMongodbTable.add(tableKey, bean1);

                bean1Id.set(bean1.getTableKey__());
                bean1UserId.set(itemBean1.getConfigId());
                bean1MapSize.set(bean1.getBeanMap().size());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2MapSize = new AtomicLong();
        AtomicLong bean2Int = new AtomicLong();
        AtomicReference<String> bean2Str = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                ItemBean itemBean = bean2.getBeanMap().get(0);
                itemBean.setConfigId(200);

                bean2.getBeanMap().remove(0);
                itemBean.setConfigId(300);

                bean2.getBeanMap().put(100, itemBean);
                itemBean.setConfigId(400);

                bean2.getBeanMap().clear();

                bean2.getBeanMap().put(200, itemBean);
                itemBean.setConfigId(500);

                bean2.getBeanMap().clear();

                bean2Id.set(bean2.getTableKey__());
                bean2MapSize.set(bean2.getBeanMap().size());

                bean2.setIntNumber(1000);
                bean2.setFloatNumber(1.111F);
                bean2.setStrValue("aaa");
                bean2.setIntNumber(2000);
                bean2.setFloatNumber(2.222F);
                bean2.setStrValue("bbb");
                bean2.setIntNumber(3000);
                bean2.setFloatNumber(3.3333333F);
                bean2.setStrValue("ccc");

                bean2Int.set(bean2.getIntNumber());
                bean2Str.set(bean2.getStrValue());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultMapSize = new AtomicLong();
        AtomicLong resultInt = new AtomicLong();
        AtomicReference<String> resultStr = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                resultMapSize.set(result.getBeanMap().size());
                resultInt.set(result.getIntNumber());
                resultStr.set(result.getStrValue());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertNotEquals(bean1MapSize.get(), resultMapSize.get());
        Assert.assertEquals(1, bean1MapSize.get());

        Assert.assertEquals(bean2MapSize.get(), resultMapSize.get());
        Assert.assertEquals(0, resultMapSize.get());

        Assert.assertEquals(bean2Int.get(), resultInt.get());
        Assert.assertEquals(bean2Str.get(), resultStr.get());
        Assert.assertEquals(3000, resultInt.get());
        Assert.assertEquals("ccc", resultStr.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecordSetBean()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        ConcurrentHashSet<Long> bean1LongSet = new ConcurrentHashSet<>();
        ConcurrentHashSet<String> bean1StrSet = new ConcurrentHashSet<>();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                bean1.getLongSet().add(100L);
                bean1LongSet.add(100L);

                String aaa = "aaa";
                bean1.getStrSet().add(aaa);
                bean1StrSet.add(aaa);

                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        ConcurrentHashSet<Long> bean2LongSet = new ConcurrentHashSet<>();
        ConcurrentHashSet<String> bean2StrSet = new ConcurrentHashSet<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                bean2.getLongSet().add(200L);
                bean2.getLongSet().add(300L);
                bean2.getLongSet().add(400L);
                bean2LongSet.add(200L);
                bean2LongSet.add(300L);
                bean2LongSet.add(400L);

                String bbb = "bbb";
                String ccc = "ccc";
                String ddd = "ddd";
                bean2StrSet.add(bbb);
                bean2StrSet.add(ccc);
                bean2StrSet.add(ddd);
                bean2.getStrSet().add(bbb);
                bean2.getStrSet().add(ccc);
                bean2.getStrSet().add(ddd);

                ComplexMongodbTable.replace(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        ConcurrentHashSet<Long> resultLongSet = new ConcurrentHashSet<>();
        ConcurrentHashSet<String> resultStrSet = new ConcurrentHashSet<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                resultLongSet.addAll(result.getLongSet());
                resultStrSet.addAll(result.getStrSet());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertEquals(bean1LongSet.size() + bean2LongSet.size(), resultLongSet.size());
        Assert.assertEquals(bean1StrSet.size() + bean2StrSet.size(), resultStrSet.size());

        Assert.assertTrue(resultLongSet.containsAll(bean1LongSet));
        Assert.assertTrue(resultLongSet.containsAll(bean2LongSet));
        Assert.assertTrue(resultStrSet.containsAll(bean1StrSet));
        Assert.assertTrue(resultStrSet.containsAll(bean2StrSet));
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testReplaceRecordSetBeanClear()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                bean1.getLongSet().add(100L);

                String aaa = "aaa";
                bean1.getStrSet().add(aaa);

                ComplexMongodbTable.add(tableKey, bean1);
                bean1Id.set(bean1.getTableKey__());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        AtomicLong bean2LongSetSize = new AtomicLong();
        AtomicLong bean2StrSetSize = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                bean2.getLongSet().add(200L);
                bean2.getLongSet().clear();

                bean2.getLongSet().add(300L);
                bean2.getLongSet().clear();

                bean2.getLongSet().add(400L);
                bean2.getLongSet().clear();

                String bbb = "bbb";
                String ccc = "ccc";
                String ddd = "ddd";
                bean2.getStrSet().add(bbb);
                bean2.getStrSet().clear();

                bean2.getStrSet().add(ccc);
                bean2.getStrSet().clear();

                bean2.getStrSet().add(ddd);
                bean2.getStrSet().clear();

                ComplexMongodbTable.replace(tableKey, bean2);
                bean2Id.set(bean2.getTableKey__());
                bean2LongSetSize.set(bean2.getLongSet().size());
                bean2StrSetSize.set(bean2.getStrSet().size());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        AtomicLong resultLongSetSize = new AtomicLong();
        AtomicLong resultStrSetSize = new AtomicLong();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                resultLongSetSize.set(result.getLongSet().size());
                resultStrSetSize.set(result.getStrSet().size());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertEquals(bean2LongSetSize.get(), resultLongSetSize.get());
        Assert.assertEquals(0, resultLongSetSize.get());
        Assert.assertEquals(bean2StrSetSize.get(), resultStrSetSize.get());
        Assert.assertEquals(0, resultStrSetSize.get());
    }

    /**
     * 测试数据更新入库。添加-存库-清缓存-更新-存库-清缓存-读取-验证
     */
    @Test
    public void testUpdateRecordSetBean()
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        AtomicLong bean1Id = new AtomicLong();
        ConcurrentHashSet<Long> bean1LongSet = new ConcurrentHashSet<>();
        ConcurrentHashSet<String> bean1StrSet = new ConcurrentHashSet<>();
        AtomicInteger bean1Int = new AtomicInteger();
        AtomicReference<String> bean1Str = new AtomicReference<>();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean1 = new ComplexTestBean();
                bean1.getLongSet().add(100L);
                bean1LongSet.add(100L);

                String aaa = "aaa";
                bean1.getStrSet().add(aaa);
                bean1StrSet.add(aaa);

                bean1.setIntNumber(1000);
                bean1.setStrValue(aaa);
                ComplexMongodbTable.add(tableKey, bean1);

                bean1Id.set(bean1.getTableKey__());
                bean1Int.set(bean1.getIntNumber());
                bean1Str.set(bean1.getStrValue());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong bean2Id = new AtomicLong();
        ConcurrentHashSet<Long> bean2LongSet = new ConcurrentHashSet<>();
        ConcurrentHashSet<String> bean2StrSet = new ConcurrentHashSet<>();
        AtomicInteger bean2Int = new AtomicInteger();
        AtomicReference<String> bean2Str = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean bean2 = ComplexMongodbTable.get(tableKey);
                bean2.getLongSet().add(200L);
                bean2.getLongSet().add(300L);
                bean2.getLongSet().add(400L);
                bean2LongSet.add(200L);
                bean2LongSet.add(300L);
                bean2LongSet.add(400L);

                String bbb = "bbb";
                String ccc = "ccc";
                String ddd = "ddd";
                bean2StrSet.add(bbb);
                bean2StrSet.add(ccc);
                bean2StrSet.add(ddd);
                bean2.getStrSet().add(bbb);
                bean2.getStrSet().add(ccc);
                bean2.getStrSet().add(ddd);

                bean2.setIntNumber(2000);
                bean2.setIntNumber(3000);
                bean2.setIntNumber(4000);

                bean2.setStrValue(bbb);
                bean2.setStrValue(ccc);
                bean2.setStrValue(ddd);

                bean2Id.set(bean2.getTableKey__());
                bean2Int.set(bean2.getIntNumber());
                bean2Str.set(bean2.getStrValue());
                return true;
            }
        }.call();
        ocean.flushInExecutor();
        TestMongodbTable.getTable().invalidateCache(tableKey);

        AtomicLong resultId = new AtomicLong();
        ConcurrentHashSet<Long> resultLongSet = new ConcurrentHashSet<>();
        ConcurrentHashSet<String> resultStrSet = new ConcurrentHashSet<>();
        AtomicInteger resultInt = new AtomicInteger();
        AtomicReference<String> resultStr = new AtomicReference<>();
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                ComplexTestBean result = ComplexMongodbTable.getNoLock(tableKey);
                resultId.set(result.getTableKey__());
                resultLongSet.addAll(result.getLongSet());
                resultStrSet.addAll(result.getStrSet());
                resultInt.set(result.getIntNumber());
                resultStr.set(result.getStrValue());
                return true;
            }
        }.call();

        Assert.assertEquals(bean1Id.get(), resultId.get());
        Assert.assertEquals(bean2Id.get(), resultId.get());
        Assert.assertEquals(tableKey, resultId.get());

        Assert.assertEquals(bean1LongSet.size() + bean2LongSet.size(), resultLongSet.size());
        Assert.assertEquals(bean1StrSet.size() + bean2StrSet.size(), resultStrSet.size());

        Assert.assertTrue(resultLongSet.containsAll(bean1LongSet));
        Assert.assertTrue(resultLongSet.containsAll(bean2LongSet));
        Assert.assertTrue(resultStrSet.containsAll(bean1StrSet));
        Assert.assertTrue(resultStrSet.containsAll(bean2StrSet));

        Assert.assertNotEquals(bean1Int.get(), bean2Int.get());
        Assert.assertNotEquals(bean1Str.get(), bean2Str.get());

        Assert.assertEquals(bean2Int.get(), resultInt.get());
        Assert.assertEquals(bean2Str.get(), resultStr.get());

        Assert.assertEquals(1000, bean1Int.get());
        Assert.assertEquals("aaa", bean1Str.get());

        Assert.assertEquals(4000, resultInt.get());
        Assert.assertEquals("ddd", resultStr.get());
    }

    @Test
    public void testDeleteRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean = new TestBean();
        addBean(tableKey, bean);
        this.ocean.flushInExecutor();
        delBean(tableKey);
        this.ocean.flushInExecutor();

        TestMongodbTable.getTable().invalidateCache(tableKey);
        TestBean result = TestMongodbTable.getNoLock(tableKey);

        Assert.assertNull(result);
    }

    /**
     * 验证数据库里整数类型的变量可以作为字符串被读取出来。
     * <br>
     * 1，确保TestMongodbTable和Int2StringMongodbTable里的name属性相同，也就是操作同一个数据库集合
     * <br>
     * 2，TestBean里int类型的userId，在Int2StringTestBean里改为String，保持名称不变
     * <br>
     * 3，通过TestMongodbTable存入TestBean，再通过Int2StringMongodbTable读取Int2StringTestBean
     * <br>
     * 4，验证Int2StringTestBean里的userId字段内容
     */
    @Test
    public void testInt2String()
    {
        int userId = 10001;
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean = new TestBean();
        bean.setUserId(userId);
        addBean(tableKey, bean);
        this.ocean.flushInExecutor();

        //        Int2StringTestBean queryResult = Int2StringMongodbTable.getNoLock(tableKey);
        //        Assert.assertEquals(Integer.toString(userId), queryResult.getUserId());
    }

    @Test
    public void testOctets()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                OctetsBean bean = new OctetsBean();
                bean.setRecordId(1);
                bean.setValue(new Octets().push(200));
                bean.getSubRecords().add(new Octets().push("hello"));
                bean.getSubRecords().add(new Octets().push("world"));
                return OctetsTestTable.add(tableKey, bean);
            }
        }.call();

        this.ocean.flushInExecutor();
        OctetsTestTable.getTable().invalidateCache(tableKey);

        OctetsBean octetsBean = OctetsTestTable.getNoLock(tableKey);
        Assert.assertEquals(200, octetsBean.getValue().popInt());
        Assert.assertEquals("world", octetsBean.getSubRecords().get(1).popString());
    }

    /**
     * 查询Mongodb里某个集合所有文档的演示，
     */
    @Test
    public void testFindAllBean()
    {
        // 删除所有的TestBean
        MongodbOceanDb mongodbOceanDb = (MongodbOceanDb)OceanDbEnum.MONGODB.getOceanDb();
        String tableName = TestMongodbTable.getTable().getName();
        List<TestBean> testBeanList = mongodbOceanDb.findAllBeanNoLock(tableName, TestBean.class);
        testBeanList.forEach(bean -> delBean(bean.getTableKey__()));

        // 添加两个新的TestBean
        long tableKey1 = ThreadLocalRandom.current().nextLong();
        int userId1 = 100;
        TestBean bean1 = new TestBean();
        bean1.setUserId(userId1);
        addBean(tableKey1, bean1);

        long tableKey2 = ThreadLocalRandom.current().nextLong();
        int userId2 = 200;
        TestBean bean2 = new TestBean();
        bean2.setUserId(userId2);
        addBean(tableKey2, bean2);

        this.ocean.flushInExecutor();
        try
        {
            Thread.sleep(1000);
        }
        catch (InterruptedException e)
        {
            throw new RuntimeException(e);
        }

        // 验证数据库里只有新添加的两个TestBean
        testBeanList = mongodbOceanDb.findAllBeanNoLock(tableName, TestBean.class);
        Assert.assertEquals(2, testBeanList.size());
        Assert.assertTrue(testBeanList.stream().anyMatch(bean -> bean.getTableKey__() == tableKey1 && bean.getUserId() == userId1));
        Assert.assertTrue(testBeanList.stream().anyMatch(bean -> bean.getTableKey__() == tableKey2 && bean.getUserId() == userId2));
    }

    private static void addBean(long beanKey, TestBean bean)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return TestMongodbTable.add(beanKey, bean);
            }
        }.call();
    }

    private static void replaceBean(long beanKey, TestBean bean)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return TestMongodbTable.replace(beanKey, bean);
            }
        }.call();
    }

    private static void delBean(long beanKey)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMongodbTable.del(beanKey);
                return true;
            }
        }.call();
    }

    @Test
    public void testCheckDeadLock() throws Exception
    {
        //        Object normalLock = new Object();
        //        new Procedure()
        //        {
        //            @Override
        //            protected boolean process() throws Exception
        //            {
        //                synchronized (normalLock)
        //                {
        //                    Thread.sleep(200);
        //                    IntIntTable.put(1, 2);
        //                }
        //                return true;
        //            }
        //        }.submit();
        //
        //        new Procedure()
        //        {
        //            @Override
        //            protected boolean process() throws Exception
        //            {
        //                IntIntTable.put(1, 1);
        //                Thread.sleep(200);
        //                synchronized (normalLock)
        //                {
        //                }
        //                return true;
        //            }
        //        }.submit();
        //        Thread.sleep(13000);
    }

    @Test
    public void t1()
    {
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                AccountData accountData = AccountMongodbTable.get("aws12");
                AccountMongodbTable.add("aws12", new AccountData());
                return true;
            }
        }.submit();
    }
}
