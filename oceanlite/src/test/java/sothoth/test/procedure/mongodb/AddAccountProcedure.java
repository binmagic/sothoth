package sothoth.test.procedure.mongodb;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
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
        AccountData accountData = new AccountData();
        accountData.setRoleId(roleId);
        accountData.setCreateTime((int)(System.currentTimeMillis() / 1000));

        boolean result = AccountMongodbTable.add(account, accountData);
        return resultType.getResult(result);
    }
}
