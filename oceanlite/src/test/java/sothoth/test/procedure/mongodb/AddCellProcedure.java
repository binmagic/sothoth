package sothoth.test.procedure.mongodb;

import org.junit.Test;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.Cell;
import sothoth.test.ocean.bean.CellBox;
import sothoth.test.ocean.table.CellMongodbTable;

public class AddCellProcedure extends Procedure
{
    private long tableId;

    public AddCellProcedure(long tableId)
    {
        this.tableId = tableId;
    }

    @Override
    protected boolean process() throws Exception
    {
        try
        {
            Cell cell = new Cell();
            cell.setId(1);
            cell.setSchematicId(10001);
            cell.setNeedTime(0.5f);

            CellBox cellBox = new CellBox();
            cellBox.setVersion(System.currentTimeMillis());
            cellBox.getNumberList().add(1L);
            cellBox.getNumberList().add(1L);
            cellBox.getNumberList().add(2L);
            cellBox.getNumberList().add(3L);
            cellBox.getCellInfo().put(1, cell);

            return CellMongodbTable.add(tableId, cellBox);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
        return false;
    }
}
