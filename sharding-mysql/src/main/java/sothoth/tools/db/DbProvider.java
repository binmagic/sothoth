package sothoth.tools.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.tools.db.dialect.Dialect;
import sothoth.tools.db.dialect.MysqlDialect;
import sothoth.tools.db.model.ModelMeta;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 数据提供者 Created by admin on 2018/12/10.
 */
public class DbProvider
{
    //TODO 事务支持
    private static final Logger log = LoggerFactory.getLogger(DbProvider.class);

    private final ThreadLocal<Connection> threadLocal = new ThreadLocal<Connection>();

    protected String dbName;

    protected Dialect dialect;

    protected DataSource dataSource;

    public DbProvider(String dbName, DataSource dataSource)
    {
        this(dbName, dataSource, new MysqlDialect());
    }

    public DbProvider(String dbName, DataSource dataSource, Dialect dialect)
    {
        this.dbName = dbName;
        this.dataSource = dataSource;
        this.dialect = dialect;
    }


    public String getDbName()
    {
        return dbName;
    }

    public DataSource getDataSource()
    {
        return dataSource;
    }

    public Connection getConnection() throws SQLException
    {
        Connection conn = threadLocal.get();
        if (conn != null)
        {
            return conn;
        }
        return dataSource.getConnection();
    }

    public boolean isInTransaction()
    {
        return threadLocal.get() != null;
    }

    public Connection getThreadLocalConnection()
    {
        return threadLocal.get();
    }

    public void setThreadLocalConnection(Connection connection)
    {
        threadLocal.set(connection);
    }

    public void removeThreadLocalConnection()
    {
        threadLocal.remove();
    }

    /**
     * 判断表格是否存在
     *
     * @param tblName 表名
     * @param columns 表的列
     * @return 是否存在/不存在
     */
    public boolean checkTable(String tblName, List<DbColumn> columns) throws SQLException
    {

        Connection conn = getConnection();
        DatabaseMetaData metaData = conn.getMetaData();
        ResultSet rs = metaData.getTables(conn.getCatalog(), null, tblName, null);
        boolean flag = rs.next();
        if (!flag)
        {
            return false;
        }
        ResultSet columnRs = metaData.getColumns(conn.getCatalog(), "%", tblName, "%");
        ResultSet primaryKeysRs = metaData.getPrimaryKeys(conn.getCatalog(), "%", tblName);

        Set<String> primaryKeys = new HashSet<>();

        while (primaryKeysRs.next())
        {
            primaryKeys.add(primaryKeysRs.getString("COLUMN_NAME"));
        }

        while (columnRs.next())
        {
            String columnName = columnRs.getString("COLUMN_NAME");
            String columnType = columnRs.getString("TYPE_NAME");
            int dataSize = columnRs.getInt("COLUMN_SIZE");
            int digits = columnRs.getInt("DECIMAL_DIGITS");
            boolean nullable = columnRs.getInt("NULLABLE") == 1 ? true : false;
            boolean isIdentity = columnRs.getString("IS_AUTOINCREMENT").equals("YES") ? true : false;
            boolean isKey = primaryKeys.contains(columnName);
            //没办法拿到字段编码
            DbColumn dbColumn = new DbColumn(columnName, columnType.toUpperCase(), dataSize, nullable, isKey, isKey ? 1 : 0, digits, isIdentity,
                    dialect.convertToObjectType(dialect.convertToDbType(columnType)));
            columns.add(dbColumn);
        }
        return true;
    }

    /**
     * 创建表
     *
     * @return 创建成功/不成功
     */
    public boolean createTable(ModelMeta modelMeta, String tableName) throws SQLException
    {
        List<String> commands = new ArrayList<>();

        dialect.createTable(modelMeta, tableName, commands);

        return execBatch(commands);
    }

    /**
     * 创建索引
     *
     * @param tblName 表名
     * @param indexes 索引
     * @return 成功与否
     */
    public boolean createIndex(String tblName, List<DbIndex> indexes) throws SQLException
    {
        List<String> commands = new ArrayList<>();

        dialect.createIndex(tblName, indexes, commands);

        return execBatch(commands);
    }

    /**
     * 创建列
     *
     * @param tblName 表名
     * @param columns 列
     * @return 创建成功/不成功
     */
    public boolean createColumn(String tblName, List<DbColumn> columns, List<DbColumn> primaryColumns) throws SQLException
    {
        List<String> commands = new ArrayList<>();

        dialect.createColumn(tblName, columns, primaryColumns, commands);

        return execBatch(commands);
    }

    private boolean execBatch(List<String> commands) throws SQLException
    {
        if (commands == null || commands.isEmpty())
        {
            return false;
        }
        Connection conn = null;
        Statement statement = null;
        try
        {
            conn = getConnection();
            statement = conn.createStatement();
            StringBuilder print = new StringBuilder(System.lineSeparator());
            print.append("----------exec batch command in ").append(dbName).append(" -----------").append(System.lineSeparator());
            for (String command : commands)
            {
                print.append(command).append(System.lineSeparator());
                statement.addBatch(command);
            }
            log.info(print.toString());
            int[] ret = statement.executeBatch();
            for (int i = 0; i < ret.length; i++)
            {
                if (ret[i] < 1)
                {
                    return false;
                }
            }
        }
        finally
        {
            close(statement, conn);
        }
        return true;
    }

    /**
     * Close ResultSet、Statement、Connection ThreadLocal support declare transaction.
     */
    public void close(ResultSet rs, Statement st, Connection conn)
    {
        if (rs != null)
        {
            try
            {
                rs.close();
            }
            catch (SQLException e)
            {
                log.error(e.getMessage(), e);
            }
        }
        if (st != null)
        {
            try
            {
                st.close();
            }
            catch (SQLException e)
            {
                log.error(e.getMessage(), e);
            }
        }

        if (threadLocal.get() == null)
        {    // in transaction if conn in threadlocal
            if (conn != null)
            {
                try
                {
                    conn.close();
                }
                catch (SQLException e)
                {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    public void close(Statement st, Connection conn)
    {
        if (st != null)
        {
            try
            {
                st.close();
            }
            catch (SQLException e)
            {
                log.error(e.getMessage(), e);
            }
        }

        if (threadLocal.get() == null)
        {    // in transaction if conn in threadlocal
            if (conn != null)
            {
                try
                {
                    conn.close();
                }
                catch (SQLException e)
                {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    public void close(Connection conn)
    {
        if (threadLocal.get() == null)        // in transaction if conn in threadlocal
        {
            if (conn != null)
            {
                try
                {
                    conn.close();
                }
                catch (SQLException e)
                {
                    throw new RuntimeException(e);
                }
            }
        }
    }

}
