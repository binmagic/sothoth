package sothoth.ocean.tablemodel;

public abstract class FlushableTable<K, V> extends Table<K, V> implements Flushable
{
    protected FlushableTable(int id, String name, String lockName)
    {
        super(id, name, lockName);
    }

    abstract boolean snapshot();
}
