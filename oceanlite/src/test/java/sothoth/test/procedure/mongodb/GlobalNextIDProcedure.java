package sothoth.test.procedure.mongodb;

import sothoth.ocean.Procedure;
import sothoth.test.ocean.table.GlobalNextID;

public class GlobalNextIDProcedure extends Procedure
{
    private Integer roleId;
    private Integer status;

    public GlobalNextIDProcedure(Integer roleId, Integer status)
    {
        this.roleId = roleId;
        this.status = status;
    }

    @Override
    protected boolean process() throws Exception
    {
        try
        {
            return GlobalNextID.add(roleId, status);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
        return false;
    }
}
