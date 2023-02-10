package sothoth.test.procedure.mongodb;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;

public class UpdateAccountProcedure extends Procedure
{
    private String account;
    private AccountData data;
    private int newRoleId;
    private ResultEnum resultType;

    public UpdateAccountProcedure(String account, AccountData data, int newRoleId, ResultEnum resultType)
    {
        this.account = account;
        this.data = data;
        this.newRoleId = newRoleId;
        this.resultType = resultType;
    }

    @Override
    protected boolean process() throws Exception
    {
        data.setRoleId(newRoleId);
        data.getFriendList().add("20003");
        data.getFriendList().add("20004");
        TestBean testBean1 = new TestBean();
        testBean1.setId(3);
        TestBean testBean2 = new TestBean();
        testBean2.setId(4);
        data.getTestBeanMap().put("tempId3", testBean1);
        data.getTestBeanMap().put("tempId4", testBean2);
        boolean result = AccountMongodbTable.replace(account, data);
        return resultType.getResult(result);
    }
}
