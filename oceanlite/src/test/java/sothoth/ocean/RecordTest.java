package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.ocean.base.DbState;
import sothoth.ocean.tablemodel.Record;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.TestMemoryTable;

public class RecordTest extends AbstractOceanTest
{
    @Test
    public void testAddRecord()
    {
        long tableKey = 19L;
        TestBean bean = new TestBean();
        bean.setId(tableKey);
        Record<Long, TestBean> record = new Record<>(TestMemoryTable.getTable(), tableKey, bean, DbState.UNKNOWN);
        record = record.duplicate();

        Assert.assertEquals(tableKey, record.getValue().getId());
    }
}
