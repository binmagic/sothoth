package sothoth.tools.db.processor;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BasicRowProcessor implements RowProcessor
{
    private static final BeanProcessor DEFAULT_CONVERT = new BeanProcessor();

    private static final BasicRowProcessor INSTANCE = new BasicRowProcessor();

    private final BeanProcessor convert;

    public BasicRowProcessor()
    {
        this(DEFAULT_CONVERT);
    }

    public BasicRowProcessor(BeanProcessor convert)
    {
        this.convert = convert;
    }

    @Deprecated
    public static BasicRowProcessor instance()
    {
        return INSTANCE;
    }

    @Override
    public Object[] toArray(ResultSet rs) throws SQLException
    {
        ResultSetMetaData meta = rs.getMetaData();
        int cols = meta.getColumnCount();
        Object[] result = new Object[cols];

        for (int i = 0; i < cols; ++i)
        {
            result[i] = rs.getObject(i + 1);
        }

        return result;
    }

    @Override
    public <T> T toBean(ResultSet rs, Class<T> type) throws SQLException
    {
        return this.convert.toBean(rs, type);
    }

    @Override
    public <T> List<T> toBeanList(ResultSet rs, Class<T> type) throws SQLException
    {
        return this.convert.toBeanList(rs, type);
    }

    @Override
    public Map<String, Object> toMap(ResultSet rs) throws SQLException
    {
        Map<String, Object> result = new CaseInsensitiveHashMap();
        ResultSetMetaData rsmd = rs.getMetaData();
        int cols = rsmd.getColumnCount();

        for (int i = 1; i <= cols; ++i)
        {
            String columnName = rsmd.getColumnLabel(i);
            if (null == columnName || 0 == columnName.length())
            {
                columnName = rsmd.getColumnName(i);
            }

            result.put(columnName, rs.getObject(i));
        }

        return result;
    }

    private static class CaseInsensitiveHashMap extends LinkedHashMap<String, Object>
    {
        private static final long serialVersionUID = -2848100435296897392L;
        private final Map<String, String> lowerCaseMap;

        private CaseInsensitiveHashMap()
        {
            this.lowerCaseMap = new HashMap();
        }

        @Override
        public boolean containsKey(Object key)
        {
            Object realKey = this.lowerCaseMap.get(key.toString().toLowerCase(Locale.ENGLISH));
            return super.containsKey(realKey);
        }

        @Override
        public Object get(Object key)
        {
            Object realKey = this.lowerCaseMap.get(key.toString().toLowerCase(Locale.ENGLISH));
            return super.get(realKey);
        }

        @Override
        public Object put(String key, Object value)
        {
            Object oldKey = this.lowerCaseMap.put(key.toLowerCase(Locale.ENGLISH), key);
            Object oldValue = super.remove(oldKey);
            super.put(key, value);
            return oldValue;
        }

        @Override
        public void putAll(Map<? extends String, ?> m)
        {
            for (Map.Entry<? extends String, ?> entry : m.entrySet())
            {
                String key = entry.getKey();
                Object value = entry.getValue();
                this.put(key, value);
            }
        }

        @Override
        public Object remove(Object key)
        {
            Object realKey = this.lowerCaseMap.remove(key.toString().toLowerCase(Locale.ENGLISH));
            return super.remove(realKey);
        }
    }
}