package sothoth.tools.db.index;

import java.util.ArrayList;
import java.util.List;

public class IndexInDb
{
    private final String indexName;
    private final List<String> columnNames = new ArrayList<>();
    private boolean unique;

    public IndexInDb(String indexName)
    {
        this.indexName = indexName;
    }

    public List<String> getColumnNames()
    {
        return columnNames;
    }

    public void setUnique(boolean unique)
    {
        this.unique = unique;
    }

    public boolean isUnique()
    {
        return unique;
    }
}
