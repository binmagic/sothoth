package sothoth.ocean.tablemodel;

import lombok.Getter;
import lombok.Setter;

public class RecordDbState
{
    @Getter
    @Setter
    private Record.DbState dbState = Record.DbState.UNKNOWN;
}
