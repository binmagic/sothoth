package sothoth.tools.db.handlers;

import sothoth.tools.db.processor.RowProcessor;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

/**
 * Created by admin on 2018/12/17.
 */
public class MapHandler implements ResultSetHandler<Map<String, Object>>
{

    private final RowProcessor convert;

    public MapHandler()
    {
        this(ArrayHandler.ROW_PROCESSOR);
    }

    public MapHandler(RowProcessor convert)
    {
        super();
        this.convert = convert;
    }

    @Override
    public Map<String, Object> handle(ResultSet rs) throws SQLException
    {
        return rs.next() ? this.convert.toMap(rs) : null;
    }
}
