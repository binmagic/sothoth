package sothoth.ocean;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.transaction.RecordKey;
import sothoth.ocean.transaction.Transaction;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.TestMemoryTable;

import java.util.Objects;

public class LockTest extends AbstractOceanTest
{
    private final long recordId = 1L;
    private final RecordKey recordKey = new RecordKey(TestMemoryTable.getTable().getLockOrder(), recordId);

    @Before
    public void setup()
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return TestMemoryTable.add(recordId, new TestBean());
            }
        }.call();
    }

    /**
     * 验证不持有锁的查询
     */
    @Test
    public void testGetNoLock()
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestBean testBean = TestMemoryTable.getNoLock(recordId);
                Assert.assertNotNull(testBean);
                Assert.assertFalse(Objects.requireNonNull(Transaction.current()).containsLock(recordKey));
                return true;
            }
        }.call();
    }

    /**
     * 验证持有锁的查询
     */
    @Test
    public void testGetWithLock()
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestBean testBean = TestMemoryTable.get(recordId);
                Assert.assertNotNull(testBean);
                Assert.assertTrue(Objects.requireNonNull(Transaction.current()).containsLock(recordKey));
                return true;
            }
        }.call();
    }
}
