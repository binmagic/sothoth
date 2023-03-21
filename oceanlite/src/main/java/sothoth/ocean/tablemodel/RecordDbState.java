package sothoth.ocean.tablemodel;

import sothoth.ocean.base.DbState;

public class RecordDbState
{
    private DbState dbState = DbState.UNKNOWN;

    public DbState getDbState()
    {
        return dbState;
    }

    public void setDbState(DbState dbState)
    {
        this.dbState = dbState;
    }
}
