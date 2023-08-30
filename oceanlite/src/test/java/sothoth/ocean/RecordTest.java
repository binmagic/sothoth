package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.ocean.base.DbState;
import sothoth.ocean.tablemodel.Record;
import sothoth.test.ocean.bean.NumberBox;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.NumberMongodbTable;
import sothoth.test.ocean.table.TestMongodbTable;

import java.util.concurrent.ThreadLocalRandom;

public class RecordTest extends AbstractOceanTest
{
    /**
     * 验证记录复制后原有内容不变，包括主键
     */
    @Test
    public void testRecordDuplicate()
    {
        final long tableKey = 19L;
        final int userId = 200;
        TestBean bean = new TestBean();
        bean.setTableKey__(tableKey);
        bean.setUserId(userId);
        Record<Long, TestBean> record = new Record<>(TestMongodbTable.getTable(), tableKey, bean, DbState.UNKNOWN);
        TestBean duplicateBean = record.duplicate().getValue();

        Assert.assertEquals(tableKey, duplicateBean.getTableKey__());
        Assert.assertEquals(userId, duplicateBean.getUserId());
    }

    /**
     * 验证数据落盘和修改并发执行的时候互不干扰，没有并发错误。
     */
    @Test
    public void testRecordChangeAndFlush()
    {
        final long tableKey = 1;
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return NumberMongodbTable.add(tableKey, new NumberBox());
            }
        }.call();

        for (int i = 0; i < 100; i++)
        {
            new Procedure()
            {
                @Override
                protected boolean process()
                {
                    NumberBox testBean = NumberMongodbTable.get(tableKey);
                    testBean.getNumbers().clear();
                    for (int i = 0; i < 1000000; i++)
                    {
                        testBean.getNumbers().add(ThreadLocalRandom.current().nextInt());
                    }
                    return true;
                }
            }.call();
        }
    }
}
