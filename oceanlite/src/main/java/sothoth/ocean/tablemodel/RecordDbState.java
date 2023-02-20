package sothoth.ocean.tablemodel;

import lombok.Getter;
import lombok.Setter;
import sothoth.ocean.base.DbState;

public class RecordDbState
{
    @Getter
    @Setter
    private DbState dbState = DbState.UNKNOWN;
}
