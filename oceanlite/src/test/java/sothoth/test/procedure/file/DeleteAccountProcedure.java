package sothoth.test.procedure.file;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.table.AccountFileTable;
import sothoth.test.procedure.ResultEnum;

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
        AccountFileTable.remove(account);
        return resultType.getResult(true);
    }
}
