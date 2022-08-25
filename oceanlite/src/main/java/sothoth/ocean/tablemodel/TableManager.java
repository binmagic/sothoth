package sothoth.ocean.tablemodel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// TODO： 这块考虑必要性，可以看看应用层
public final class TableManager
{
    private static final TableManager INSTANCE = new TableManager();

    public static TableManager getInstance()
    {
        return INSTANCE;
    }

    private int id;

    private final Map<Integer, Table<?, ?>> tables = new HashMap<>();

    public int getId()
    {
        return id;
    }

    public void setId(int id)
    {
        this.id = id;
    }

    public Table<?, ?> getTable(int id)
    {
        return tables.get(id);
    }

    public void addTable(Table<?, ?> table)
    {
        if (tables.put(table.getId(), table) != null)
        {
            throw new RuntimeException("duplicated table id " + table.getId());
        }
    }

    public List<FileTable<?, ?>> getChangedTables()
    {
        List<FileTable<?, ?>> changedTables = new ArrayList<>();
        for (Table<?, ?> table : tables.values())
        {
            if (table instanceof FileTable<?, ?>)
            {
                FileTable<?, ?> fileTable = (FileTable<?, ?>)table;
                if (fileTable.snapshot())
                {
                    changedTables.add(fileTable);
                }
            }
        }
        return changedTables;
    }

    public String dumpFileTableCacheSize()
    {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Table<?, ?> table : tables.values())
        {
            if (!(table instanceof FileTable<?, ?>))
            {
                continue;
            }

            if (!first)
            {
                sb.append(',');
            }

            first = false;
            sb.append(table.getName());
            sb.append(':');
            sb.append(((FileTable<?, ?>)table).getCacheSize());
        }

        return sb.toString();
    }
}
