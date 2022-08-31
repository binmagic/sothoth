package sothoth.test.procedure;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.Account2AccountData;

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
        boolean result = Account2AccountData.replace(account, data);
        return resultType.getResult(result);
    }
}
