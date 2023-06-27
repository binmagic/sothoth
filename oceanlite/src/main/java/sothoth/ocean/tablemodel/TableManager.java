package sothoth.ocean.tablemodel;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// TODO： 这块考虑必要性，可以看看应用层
public final class TableManager
{
    private static final TableManager INSTANCE = new TableManager();

    public static TableManager getInstance()
    {
        return INSTANCE;
    }

    /**
     * 整个系统会部署很多组数据库，这是数据库的唯一标识，取值范围是0-4095
     */
    private int databaseId;

    private final Map<Integer, Table<?, ?>> tables = new HashMap<>();

    private final Map<String, Table<?, ?>> tableName2Table = new HashMap<>();

    public int getDatabaseId()
    {
        return databaseId;
    }

    public void setDatabaseId(int databaseId)
    {
        this.databaseId = databaseId;
    }

    public Table<?, ?> getTable(int id)
    {
        return tables.get(id);
    }

    public Table<?, ?> getTable(String name)
    {
        return tableName2Table.get(name);
    }

    public Collection<Table<?, ?>> getAllTable()
    {
        return tables.values();
    }

    private static ThreadLocal<Boolean> LOADING = new ThreadLocal<>();

    public static boolean isLoading()
    {
        Boolean b = LOADING.get();
        return b != null && b;
    }

    public static void setLoading()
    {
        LOADING.set(true);
    }

    public static void unsetLoading()
    {
        LOADING.set(false);
    }

    public void addTable(Table<?, ?> table)
    {
        if (tables.put(table.getId(), table) != null)
        {
            throw new RuntimeException("duplicated table id " + table.getId());
        }
        if (tableName2Table.put(table.name, table) != null)
        {
            throw new RuntimeException("duplicated table name " + table.getName());
        }
    }

    public List<FlushableTable<?, ?>> getChangedTables()
    {
        return tables.values().stream().filter(t -> t instanceof FlushableTable).map(t -> (FlushableTable<?, ?>)t).filter(Flushable::snapshot)
                   .collect(Collectors.toList());
    }

    public String dumpFileTableCacheSize()
    {
        return tables.values().stream().filter(t -> t instanceof FileTable).map(t -> (FileTable<?, ?>)t).map(t -> t.getName() + ":" + t.getCacheSize())
                   .collect(Collectors.joining(","));
    }
}
