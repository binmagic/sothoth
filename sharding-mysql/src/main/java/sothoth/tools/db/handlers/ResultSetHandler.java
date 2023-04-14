package sothoth.tools.db.handlers;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Created by admin on 2018/12/13.
 */
public interface ResultSetHandler<T>
{
    T handle(ResultSet rs) throws SQLException;
}
