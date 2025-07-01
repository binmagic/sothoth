package sothoth.tools.db;

import sothoth.tools.db.column.ColumnAttr;
import sothoth.tools.db.column.ColumnType;

public class TableColumn
{
    private final TableBeanMeta tableBeanMeta;
    private final String name;
    private final ColumnType type;
    private final ColumnAttr attr;

    public TableColumn(TableBeanMeta tableBeanMeta, String name, ColumnType type, ColumnAttr attr)
    {
        this.tableBeanMeta = tableBeanMeta;
        this.name = name;
        this.type = type;
        this.attr = attr;
    }

    public String getName()
    {
        return name;
    }

    public ColumnType getType()
    {
        return type;
    }

    public ColumnAttr getAttr()
    {
        return attr;
    }

    public TableBeanMeta getTableBeanMeta()
    {
        return tableBeanMeta;
    }
}
