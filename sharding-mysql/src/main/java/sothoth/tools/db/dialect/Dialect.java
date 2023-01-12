package sothoth.tools.db.dialect;

import sothoth.tools.db.DbColumn;
import sothoth.tools.db.DbIndex;
import sothoth.tools.db.model.ModelMeta;
import sothoth.tools.db.tools.ObjectUtils;

import java.math.BigInteger;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * 数据库方言抽象 Created by admin on 2018/12/13.
 */
public abstract class Dialect
{
    /**
     * 格式化名称
     *
     * @param name tablename 、 columnname
     * @return
     */
    public abstract String formatName(String name);

    /**
     * 以分隔符连接
     *
     * @param str 分隔符
     * @param keys 名称
     * @return key1, key2
     */
    public abstract String formatQueryColumn(String str, List<String> keys);

    /**
     * 以分隔符连接
     *
     * @param str 分隔符
     * @param keys 名称
     * @return key1, key2
     */
    public abstract String formatQueryColumn(String str, String[] keys);

    /**
     * 获取创建索引SQL
     *
     * @param tblName 表名
     * @param indexs 索引定义
     * @param commands 返回要执行的SQL列表
     */
    public abstract void createIndex(String tblName, List<DbIndex> indexs, List<String> commands);

    /**
     * 生成创建列的SQL
     *
     * @param tblName 表名
     * @param columns 列集合
     * @param commands 返回要执行的sql列表
     */
    public abstract void createColumn(String tblName, List<DbColumn> columns, List<DbColumn> primaryColumns, List<String> commands);

    /**
     * 生成创建表的SQL
     *
     * @param commands 返回要执行的sql列表
     */
    public abstract void createTable(ModelMeta modelMeta, String tableName, List<String> commands);

    /**
     * 转换DB所使用的类型
     *
     * @param type Java类型
     * @param dbType 数据库类型
     * @param length 长度
     * @param scale 小数位
     * @param isKey 是否主键
     * @param name 名称
     * @return 数据库类型  VARCHAR、DATETIME...
     */
    public abstract String convertToDbType(Class type, String dbType, int length, int scale, boolean isKey, String name);

    /**
     * 根据数据库类型转换为Types
     *
     * @param type 数据库类型
     * @return
     * @see java.sql.Types
     */
    public abstract int convertToDbType(String type);

    /**
     * 根据Types转换为Java Class
     *
     * @param sqlDbType
     * @return java 类型
     * @see java.sql.Types
     */
    public abstract Class convertToObjectType(int sqlDbType);


    /**
     * fillStatement 时处理日期类型
     */
    protected void fillStatementHandleDateType(PreparedStatement pst, Object... paras) throws SQLException
    {
        for (int i = 0; i < paras.length; i++)
        {
            Object value = paras[i];
            if (value instanceof java.util.Date)
            {
                if (value instanceof java.sql.Date)
                {
                    pst.setDate(i + 1, (java.sql.Date)value);
                }
                else if (value instanceof java.sql.Timestamp)
                {
                    pst.setTimestamp(i + 1, (java.sql.Timestamp)value);
                }
                else
                {
                    java.util.Date d = (java.util.Date)value;
                    pst.setTimestamp(i + 1, new java.sql.Timestamp(d.getTime()));
                }
            }
            else
            {
                pst.setObject(i + 1, value);
            }
        }
    }

    /**
     * @param pKeys
     */
    public void trimPrimaryKeys(String[] pKeys)
    {
        for (int i = 0; i < pKeys.length; i++)
        {
            pKeys[i] = pKeys[i].trim();
        }
    }

    public boolean isPrimaryKey(String colName, String[] pKeys)
    {
        for (String pKey : pKeys)
        {
            if (colName.equalsIgnoreCase(pKey))
            {
                return true;
            }
        }
        return false;
    }

    public void fillStatement(PreparedStatement pst, List<Object> paras) throws SQLException
    {
        for (int i = 0, size = paras.size(); i < size; i++)
        {
            pst.setObject(i + 1, paras.get(i));
        }
    }


    /**
     * 用于获取 Model.save() 以后自动生成的主键值，可通过覆盖此方法实现更精细的控制 目前只有 PostgreSqlDialect，覆盖过此方法
     */
    public void getModelGeneratedKey(Object model, PreparedStatement pst, ModelMeta meta) throws SQLException, NoSuchFieldException, IllegalAccessException
    {
        String[] pKeys = meta.getPrimaryKey();
        ResultSet rs = pst.getGeneratedKeys();
        for (String pKey : pKeys)
        {
            if (rs.next())
            {
                Class<?> colType = meta.getColumnType(pKey);
                if (colType != null)
                {    // 支持没有主键的用法，有人将 model 改造成了支持无主键:济南-费小哥
                    if (colType == Integer.class || colType == int.class)
                    {
                        ObjectUtils.set(model, pKey, rs.getInt(1));
                    }
                    else if (colType == Long.class || colType == long.class)
                    {
                        ObjectUtils.set(model, pKey, rs.getLong(1));
                    }
                    else if (colType == BigInteger.class)
                    {
                        //processGeneratedBigIntegerKey(model, pKey, rs.getObject(1));
                    }
                    else
                    {
                        ObjectUtils.set(model, pKey, rs.getObject(1));
                        //model.set(pKey, rs.getObject(1));	// It returns Long for int colType for mysql
                    }
                }
            }
        }
    }

    public abstract void forModelSave(String tblName, ModelMeta meta, Map<String, Object> attrs, StringBuilder sql, List<Object> paras);

    public abstract void forModelUpdate(String tblName, ModelMeta meta, Map<String, Object> attrs, StringBuilder sql, List<Object> paras);

    public abstract String forModelFindById(String tblName, ModelMeta meta, String columns);

    public abstract String forModelFindByColumns(String tblName, ModelMeta meta, String[] columns, String selectColumns);

    public abstract String forModelDelByColumns(String tblName, ModelMeta meta, String[] columns);

    public abstract String forModelDelById(String tblName, ModelMeta meta);
}
