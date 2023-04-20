package sothoth.tools.db.model;

import sothoth.tools.db.tools.ObjectUtils;

import java.lang.reflect.InvocationTargetException;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by admin on 2018/12/11.
 */
public class ModelBuilder
{
    @SuppressWarnings("unchecked")
    public static <T> List<T> build(ResultSet rs, Class<T> modelClass)
            throws SQLException, IllegalAccessException, InstantiationException, NoSuchFieldException, NoSuchMethodException, InvocationTargetException
    {
        List<T> result = new ArrayList<T>();
        ResultSetMetaData rsmd = rs.getMetaData();
        int columnCount = rsmd.getColumnCount();
        String[] labelNames = new String[columnCount + 1];
        int[] types = new int[columnCount + 1];
        buildLabelNamesAndTypes(rsmd, labelNames, types);
        while (rs.next())
        {
            Object ar = modelClass.getConstructor().newInstance();
            ModelMeta meta = ModelMetaMapper.getModelMeta(modelClass);
            for (int i = 1; i <= columnCount; i++)
            {
                //当手动在数据库增加字段，或者增加字段后没重启可能是空的。不处理
                String columnMapping = meta.getPropertyName(labelNames[i]);

                if (columnMapping == null)
                {
                    continue;
                }

                Object value = processColumn(rs, i, meta.getPropertyType(columnMapping));
                ObjectUtils.set(ar, columnMapping, value);
            }
            result.add((T)ar);
        }
        return result;
    }

    @SuppressWarnings("checkstyle:ReturnCount")
    protected static Object processColumn(ResultSet rs, int index, Class<?> propType) throws SQLException
    {
        if (!propType.isPrimitive() && rs.getObject(index) == null)
        {
            return null;
        }

        if (propType.equals(String.class))
        {
            return rs.getString(index);
        }
        else if (propType.equals(Integer.TYPE) || propType.equals(Integer.class))
        {
            return rs.getInt(index);
        }
        else if (propType.equals(Boolean.TYPE) || propType.equals(Boolean.class))
        {
            return rs.getBoolean(index);
        }
        else if (propType.equals(Long.TYPE) || propType.equals(Long.class))
        {
            return rs.getLong(index);
        }
        else if (propType.equals(Double.TYPE) || propType.equals(Double.class))
        {
            return rs.getDouble(index);
        }
        else if (propType.equals(Float.TYPE) || propType.equals(Float.class))
        {
            return rs.getFloat(index);
        }
        else if (propType.equals(Short.TYPE) || propType.equals(Short.class))
        {
            return rs.getShort(index);
        }
        else if (propType.equals(Byte.TYPE) || propType.equals(Byte.class))
        {
            return rs.getByte(index);
        }
        else if (propType.equals(Timestamp.class))
        {
            return rs.getTimestamp(index);
        }
        else if (propType.equals(SQLXML.class))
        {
            return rs.getSQLXML(index);
        }
        else
        {
            return rs.getObject(index);
        }
    }

    public static void buildLabelNamesAndTypes(ResultSetMetaData rsmd, String[] labelNames, int[] types) throws SQLException
    {
        for (int i = 1; i < labelNames.length; i++)
        {
            labelNames[i] = rsmd.getColumnLabel(i);
            types[i] = rsmd.getColumnType(i);
        }
    }
}
