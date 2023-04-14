package sothoth.tools.db.handlers;

import sothoth.tools.db.processor.RowProcessor;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Created by admin on 2018/12/13.
 */
public class BeanHandler<T> implements ResultSetHandler<T>
{
    private RowProcessor convert;

    private Class<T> type;

    public BeanHandler(Class<T> type)
    {
        this(type, ArrayHandler.ROW_PROCESSOR);
    }

    public BeanHandler(Class<T> type, RowProcessor convert)
    {
        this.type = type;
        this.convert = convert;
    }

    @Override
    public T handle(ResultSet rs) throws SQLException
    {
        return convert.toBean(rs, type);
    }
}
