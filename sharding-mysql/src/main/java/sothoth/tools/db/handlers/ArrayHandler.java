package sothoth.tools.db.handlers;

import sothoth.tools.db.processor.BasicRowProcessor;
import sothoth.tools.db.processor.RowProcessor;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Created by admin on 2018/12/13.
 */
public class ArrayHandler implements ResultSetHandler<Object[]>
{
    public static final RowProcessor ROW_PROCESSOR = new BasicRowProcessor();

    private static final Object[] EMPTY_ARRAY = new Object[0];

    private final RowProcessor convert;


    public ArrayHandler()
    {
        this(ROW_PROCESSOR);
    }

    public ArrayHandler(RowProcessor convert)
    {
        this.convert = convert;
    }

    @Override
    public Object[] handle(ResultSet rs) throws SQLException
    {
        return rs.next() ? this.convert.toArray(rs) : EMPTY_ARRAY;
    }
}
