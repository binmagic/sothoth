package sothoth.test.procedure.mongodb;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.table.LongStrTable;

public class Role2AccountProcedure extends Procedure
{
    private Long roleId;
    private String account;

    public Role2AccountProcedure(Long roleId, String account)
    {
        this.roleId = roleId;
        this.account = account;
    }

    @Override
    protected boolean process() throws Exception
    {
        return LongStrTable.add(roleId, account);
    }
}
