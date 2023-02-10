package sothoth.test.procedure.mongodb;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;

public class AddAccountProcedure extends Procedure
{
    private String account;
    private int roleId;
    private ResultEnum resultType;

    public AddAccountProcedure(String account, int roleId, ResultEnum resultType)
    {
        this.account = account;
        this.roleId = roleId;
        this.resultType = resultType;
    }

    @Override
    protected boolean process() throws Exception
    {
        AccountData data = new AccountData();
        data.setRoleId(roleId);
        data.setCreateTime((int)(System.currentTimeMillis() / 1000));
        data.getFriendList().add("20001");
        data.getFriendList().add("20002");
        TestBean testBean1 = new TestBean();
        testBean1.setId(1);
        TestBean testBean2 = new TestBean();
        testBean2.setId(2);
        data.getTestBeanMap().put("tempId1", testBean1);
        data.getTestBeanMap().put("tempId2", testBean2);
        boolean result = AccountMongodbTable.add(account, data);
        return resultType.getResult(result);
    }
}
