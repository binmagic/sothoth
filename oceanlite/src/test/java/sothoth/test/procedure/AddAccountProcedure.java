package sothoth.test.procedure;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.Account2AccountData;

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

        boolean result = Account2AccountData.add(account, accountData);
        return resultType.getResult(result);
    }
}
