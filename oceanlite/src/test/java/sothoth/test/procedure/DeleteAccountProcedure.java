package sothoth.test.procedure;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.table.Account2AccountData;

public class DeleteAccountProcedure extends Procedure
{
    private String account;
    private ResultEnum resultType;

    public DeleteAccountProcedure(String account, ResultEnum resultType)
    {
        this.account = account;
        this.resultType = resultType;
    }

    @Override
    protected boolean process() throws Exception
    {
        Account2AccountData.remove(account);
        return resultType.getResult(true);
    }
}
