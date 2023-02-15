package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.transaction.Transaction;
import sothoth.ocean.transaction.log.BasicLog;
import sothoth.test.ocean.bean.TestBean;

public class TransactionTest
{
    /**
     * 演示在回滚操作中事务、保存点、Field和Log之间如何协调配合
     */
    @Test
    public void testSavepointRollback()
    {
        class TestBeanSessionKeyField extends Field
        {
            private final String oldSessionKey;

            public TestBeanSessionKeyField(TestBean parent, String oldSessionKey)
            {
                super(parent, "sessionKey");
                this.oldSessionKey = oldSessionKey;
            }

            private TestBean parentBean()
            {
                return (TestBean)getParent();
            }

            @Override
            public Log createLog()
            {
                return new BasicLog<>(this, oldSessionKey)
                {
                    @Override
                    public void rollback()
                    {
                        parentBean().setSessionKey(old);
                    }
                };
            }
        }

        TestBean testBean = new TestBean();
        testBean.setSessionKey("ABCD");
        Field field = new TestBeanSessionKeyField(testBean, testBean.getSessionKey());
        testBean.setSessionKey("QWER");

        Transaction transaction = Transaction.begin();
        transaction.beginSavePoint();
        int point = transaction.beginSavePoint();
        transaction.addLog(field);
        transaction.beginSavePoint();
        transaction.rollback(point);

        Assert.assertEquals(1, transaction.getSavePointSize());
        Assert.assertEquals("ABCD", testBean.getSessionKey());
    }
}
