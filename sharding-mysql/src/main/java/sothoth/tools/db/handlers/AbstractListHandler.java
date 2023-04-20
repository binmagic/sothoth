package sothoth.tools.db.handlers;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by admin on 2018/12/17.
 */
public abstract class AbstractListHandler<T> implements ResultSetHandler<List<T>>
{
    @Override
    public List<T> handle(ResultSet rs) throws SQLException
    {
        List<T> rows = new ArrayList<T>();
        while (rs.next())
        {
            rows.add(this.handleRow(rs));
        }
        return rows;
    }

    protected abstract T handleRow(ResultSet rs) throws SQLException;
}
