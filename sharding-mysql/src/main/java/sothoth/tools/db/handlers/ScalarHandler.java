package sothoth.tools.db.handlers;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Created by admin on 2018/12/13.
 */
public class ScalarHandler<T> implements ResultSetHandler<T>
{
    private final int columnIndex;

    private final String columnName;

    public ScalarHandler()
    {
        this(1, (String)null);
    }

    public ScalarHandler(int columnIndex)
    {
        this(columnIndex, (String)null);
    }

    public ScalarHandler(String columnName)
    {
        this(1, columnName);
    }

    private ScalarHandler(int columnIndex, String columnName)
    {
        this.columnIndex = columnIndex;
        this.columnName = columnName;
    }

    @Override
    public T handle(ResultSet rs) throws SQLException
    {
        return rs.next() ? (T)(this.columnName == null ? rs.getObject(this.columnIndex) : rs.getObject(this.columnName)) : null;
    }
}