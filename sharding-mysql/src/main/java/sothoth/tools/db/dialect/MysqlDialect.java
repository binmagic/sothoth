package sothoth.tools.db.dialect;

import sothoth.tools.db.DbColumn;
import sothoth.tools.db.DbIndex;
import sothoth.tools.db.DbTable;
import sothoth.tools.db.model.ColumnDbType;
import sothoth.tools.db.model.ModelMeta;
import sothoth.tools.db.model.TypeMapping;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by admin on 2018/12/13.
 */
public class MysqlDialect extends Dialect
{

    @Override
    public String formatName(String name)
    {
        if (name.startsWith("`") || name.contains("("))
        {
            return name;
        }

        return String.format("`%s`", name);
    }

    @Override
    public String formatQueryColumn(String str, List<String> keys)
    {
        String[] newKeys = new String[keys.size()];
        for (int i = 0; i < keys.size(); i++)
        {
            newKeys[i] = formatName(keys.get(i));
        }
        return String.join(str, newKeys);
    }

    @Override
    public String formatQueryColumn(String str, String[] keys)
    {
        String[] newKeys = new String[keys.length];
        for (int i = 0; i < keys.length; i++)
        {
            newKeys[i] = formatName(keys[i]);
        }
        return String.join(str, newKeys);
    }

    @Override
    public void fillStatement(PreparedStatement pst, List<Object> paras) throws SQLException
    {
        fillStatementHandleDateType(pst, paras.toArray());
    }

    @Override
    public void forModelSave(String tblName, ModelMeta meta, Map<String, Object> attrs, StringBuilder sql, List<Object> paras)
    {
        sql.append("insert into ").append(formatName(tblName)).append("(");
        StringBuilder temp = new StringBuilder(") values(");
        for (Map.Entry<String, Object> e : attrs.entrySet())
        {
            if (meta.hasColumnLabel(e.getKey()))
            {
                String colName = e.getKey();
                if (paras.size() > 0)
                {
                    sql.append(", ");
                    temp.append(", ");
                }
                sql.append(formatName(colName));
                temp.append('?');
                paras.add(e.getValue());
            }
        }
        sql.append(temp.toString()).append(')');
    }

    @Override
    public void forModelUpdate(String tblName, ModelMeta meta, Map<String, Object> attrs, StringBuilder sql, List<Object> paras)
    {
        sql.append("update ").append(formatName(tblName)).append(" set ");
        String[] pKeys = meta.getPrimaryKey();
        for (Map.Entry<String, Object> e : attrs.entrySet())
        {
            String colName = e.getKey();
            if (!isPrimaryKey(colName, pKeys) && meta.hasColumnLabel(colName))
            {
                if (paras.size() > 0)
                {
                    sql.append(", ");
                }
                sql.append(formatName(colName)).append(" = ? ");
                paras.add(e.getValue());
            }
        }
        sql.append(" where ");
        int i = 0;
        for (String pKey : pKeys)
        {
            if (i > 0)
            {
                sql.append(" and ");
            }
            sql.append(formatName(pKey)).append(" = ?");
            paras.add(attrs.get(pKey));
            i++;
        }
    }

    @Override
    public String forModelFindById(String tblName, ModelMeta meta, String columns)
    {
        StringBuilder sql = new StringBuilder("select ");
        columns = columns.trim();
        if ("*".equals(columns))
        {
            sql.append('*');
        }
        else
        {
            String[] arr = columns.split(",");
            for (int i = 0; i < arr.length; i++)
            {
                if (i > 0)
                {
                    sql.append(',');
                }
                sql.append('`').append(arr[i].trim()).append('`');
            }
        }

        sql.append(" from `");
        sql.append(tblName);
        sql.append("` where ");
        int i = 0;
        for (String pKey : meta.getPrimaryKey())
        {
            if (i > 0)
            {
                sql.append(" and ");
            }
            sql.append(formatName(pKey)).append(" = ?");
            i++;
        }

        return sql.toString();
    }

    @Override
    public String forModelFindByColumns(String tblName, ModelMeta meta, String[] columns, String selectColumns)
    {
        StringBuilder sql = new StringBuilder("select ");
        selectColumns = selectColumns.trim();
        if ("*".equals(selectColumns))
        {
            sql.append('*');
        }
        else
        {
            String[] arr = selectColumns.split(",");
            for (int i = 0; i < arr.length; i++)
            {
                if (i > 0)
                {
                    sql.append(',');
                }
                sql.append('`').append(arr[i].trim()).append('`');
            }
        }
        sql.append(" from `");
        sql.append(tblName);
        sql.append("` where ");
        int i = 0;
        for (String column : columns)
        {
            if (i > 0)
            {
                sql.append(" and ");
            }
            sql.append(formatName(column)).append(" = ?");
            i++;
        }
        return sql.toString();
    }

    @Override
    public String forModelDelByColumns(String tblName, ModelMeta meta, String[] columns)
    {
        StringBuilder sql = new StringBuilder("delete ");

        sql.append(" from `");
        sql.append(tblName);
        sql.append("` where ");
        int i = 0;
        for (String column : columns)
        {
            if (i > 0)
            {
                sql.append(" and ");
            }
            sql.append(formatName(column)).append(" = ?");
            i++;
        }
        return sql.toString();
    }

    @Override
    public String forModelDelById(String tblName, ModelMeta meta)
    {
        StringBuilder sql = new StringBuilder("delete ");
        sql.append(" from `");
        sql.append(tblName);
        sql.append("` where ");
        int i = 0;
        for (String pKey : meta.getPrimaryKey())
        {
            if (i > 0)
            {
                sql.append(" and ");
            }
            sql.append(formatName(pKey)).append(" = ?");
            i++;
        }
        return sql.toString();
    }

    @Override
    public void createIndex(String tblName, List<DbIndex> indexes, List<String> commands)
    {
        for (DbIndex index : indexes)
        {
            String using = "";
            if (index.getIndexType() != DbIndex.IndexType.FULLTEXT)
            {
                using = "USING " + index.getIndexMethod();
            }

            String type = "";

            if (index.getIndexType() != DbIndex.IndexType.NORMAL)
            {
                type = index.getIndexType().name();
            }

            commands.add(String.format("CREATE %s INDEX %s ON %s(%s) %s ;", type, index.getName(), tblName, formatQueryColumn(",", index.getFields()), using));
        }
    }

    @Override
    public void createColumn(String tblName, List<DbColumn> columns, List<DbColumn> primaryColumns, List<String> commands)
    {
        StringBuilder command = new StringBuilder();
        command.append(String.format("ALTER TABLE %s", formatName(tblName)));
        command.append(" ADD COLUMN(");
        List<String> keys = new ArrayList<>();
        List<String> uniques = new ArrayList<>();
        AtomicInteger identityNo = new AtomicInteger(0);

        boolean hasColumn = checkProcessColumns(command, columns, keys, uniques, identityNo, false);

        command.append(")");

        if (hasColumn)
        {
            commands.add(command.toString());
            if (identityNo.get() > 0)
            {
                commands.add(String.format("ALTER TABLE %s AUTO_INCREMENT=%s;", tblName, identityNo));
            }
        }

        command.delete(0, command.length());
        List<DbColumn> keyColumns = new ArrayList();
        boolean dropPrimary = false;
        for (DbColumn dbColumn : columns)
        {
            if (!dbColumn.isModify())
            {
                continue;
            }
            if (dbColumn.isKey() || dbColumn.getKeyNo() > 0)
            {
                dropPrimary = true;
            }
            if (dbColumn.isKey())
            {
                keyColumns.add(dbColumn);
                continue;
            }
            //ALTER TABLE `test`.`tb1`     CHANGE `Id4` `Id4t` BIGINT(20) NULL ;
            commands.add(
                    String.format("ALTER TABLE %s CHANGE %s %s %s %s %s ;", formatName(tblName), formatName(dbColumn.getName()), formatName(dbColumn.getName()),
                            convertToDbType(dbColumn.getType(), dbColumn.getDbType(), dbColumn.getLength(), dbColumn.getScale(), dbColumn.isKey(),
                                    dbColumn.getName()), isSetCharacter(dbColumn.getDbType()) ? "CHARACTER SET " + dbColumn.getCharacter() : "",
                            dbColumn.isNullable() ? "" : " NOT NULL"));
        }

        if (keyColumns.size() > 0)
        {
            String[] keyArray = new String[keyColumns.size()];
            int i = 0;
            for (DbColumn keyColumn : keyColumns)
            {
                keyArray[i] = formatName(keyColumn.getName());
                commands.add(String.format("ALTER TABLE %s CHANGE %s %s %s not null;", formatName(tblName), formatName(keyColumn.getName()),
                        formatName(keyColumn.getName()),
                        convertToDbType(keyColumn.getType(), keyColumn.getDbType(), keyColumn.getLength(), keyColumn.getScale(), keyColumn.isKey(),
                                keyColumn.getName()), isSetCharacter(keyColumn.getDbType()) ? "CHARACTER SET " + keyColumn.getCharacter() : ""));
                command.append(System.lineSeparator());
                i++;
            }
        }

        if (dropPrimary)
        {
            commands.add(0, String.format("ALTER TABLE %s DROP PRIMARY KEY;", tblName));

            if (primaryColumns.size() > 0)
            {
                String[] keyArray = new String[primaryColumns.size()];
                for (int i = 0; i < primaryColumns.size(); i++)
                {
                    keyArray[i] = formatName(primaryColumns.get(i).getName());
                }
                commands.add(String.format("ALTER TABLE %s ADD PRIMARY KEY (%s);", tblName, formatQueryColumn(",", keyArray)));
            }
        }
    }

    @Override
    public void createTable(ModelMeta meta, String tableName, List<String> commands)
    {
        List<DbColumn> dbColumns = meta.getDbColumns();
        final DbTable dbTable = meta.getTable();

        StringBuilder command = new StringBuilder();
        command.append(String.format("CREATE TABLE %s", formatName(tableName)));
        command.append("(").append(System.lineSeparator());
        List<String> keys = new ArrayList<>();
        List<String> uniques = new ArrayList<>();
        AtomicInteger identityNo = new AtomicInteger(0);

        checkProcessColumns(command, dbColumns, keys, uniques, identityNo, false);

        if (keys.size() > 0)
        {
            command.append(",");
            command.append(String.format("PRIMARY KEY (%s)", formatQueryColumn(",", keys)));
        }
        if (uniques.size() > 0)
        {
            command.append(",");
            command.append(String.format("UNIQUE KEY (%s)", formatQueryColumn(",", uniques)));
        }
        String charSet = "DEFAULT CHARACTER SET=" + dbTable.getCharacter();
        String autoincrement = identityNo.get() > 0 ? " AUTO_INCREMENT=" + identityNo : "";

        command.append(System.lineSeparator()).append(String.format(")%s ENGINE=%s %s;", autoincrement, dbTable.getEngine(), charSet));

        commands.add(command.toString());
    }

    private boolean checkProcessColumns(StringBuilder command, List<DbColumn> columns, List<String> keys, List<String> uniques, AtomicInteger identityNo,
            boolean isModify)
    {
        int index = 0;
        for (DbColumn column : columns)
        {
            if (isModify != column.isModify())
            {
                continue;
            }
            if (index > 0)
            {
                command.append(",").append(System.lineSeparator());
            }

            if (column.isKey())
            {
                keys.add(formatName(column.getName()));
            }
            if (column.isUnique())
            {
                uniques.add(formatName(column.getName()));
            }
            if (column.isIdentity())
            {
                identityNo.set(column.getIdentityNo());
            }

            command.append(String.format("%s %s %s %s%s", formatName(column.getName()),
                    convertToDbType(column.getType(), column.getDbType(), column.getLength(), column.getScale(), column.isKey(), column.getName()),
                    isSetCharacter(column.getDbType()) ? " CHARACTER SET " + column.getCharacter() : "", column.isNullable() ? "" : " NOT NULL",
                    column.isIdentity() ? " AUTO_INCREMENT" : ""));

            index++;
        }
        return index > 0;
    }

    private boolean isSetCharacter(String dbType)
    {

        if ("VARCHAR".equals(dbType) || "CHAR".equals(dbType) || "TINYTEXT".equals(dbType) || "TEXT".equals(dbType) || "MEDIUMTEXT".equals(dbType)
                    || "LONGTEXT".equals(dbType) || "SET".equals(dbType))
        {
            return true;
        }
        return false;
    }

    @Override
    public int convertToDbType(String sqlDbType)
    {
        int dbType = Types.BLOB;
        switch (sqlDbType.toLowerCase())
        {
            case "int":
                dbType = Types.INTEGER;
                break;
            case "varchar":
                dbType = Types.VARCHAR;
                break;
            case "bit":
                dbType = Types.BIT;
                break;
            case "datetime":
                dbType = Types.DATE;
                break;
            case "numeric":
            case "decimal":
                dbType = Types.DECIMAL;
                break;
            case "double":
                dbType = Types.DOUBLE;
                break;
            case "float":
                dbType = Types.FLOAT;
                break;
            case "image":
                dbType = Types.BLOB;
                break;
            case "text":
                dbType = Types.LONGNVARCHAR;
                break;
            case "bigint":
                dbType = Types.BIGINT;
                break;
            case "binary":
                dbType = Types.BINARY;
                break;
            case "char":
                dbType = Types.CHAR;
                break;
            case "timestamp":
                dbType = Types.TIMESTAMP;
                break;
            case "smallint":
                dbType = Types.SMALLINT;
                break;
            case "tinyint":
                dbType = Types.TINYINT;
                break;
            case "varbinary":
                dbType = Types.VARBINARY;
                break;
            case "xml":
            case "longtext":
                dbType = Types.LONGVARCHAR;
                break;
            default:
                break;
        }
        return dbType;
    }

    @SuppressWarnings("checkstyle:ReturnCount")
    @Override
    public String convertToDbType(Class type, String dbType, int length, int scale, boolean isKey, String name)
    {
        if (dbType.equals(ColumnDbType.TEXT.name()) || dbType.equals(ColumnDbType.LONGTEXT.name()) || dbType.equals(ColumnDbType.LONGBLOB.name()))
        {
            return ColumnDbType.valueOf(dbType).name();
        }
        if (Short.class.isAssignableFrom(type) || Short.TYPE == type)
        {
            return "SMALLINT";
        }
        if (Integer.class.isAssignableFrom(type) || Integer.TYPE == type)
        {
            return "INT";
        }
        if (Boolean.class.isAssignableFrom(type) || Boolean.TYPE == type)
        {
            return "BIT";
        }
        if (java.util.Date.class.isAssignableFrom(type))
        {
            return "DATETIME";
        }
        if (BigDecimal.class.isAssignableFrom(type))
        {
            return "DECIMAL(18, " + (scale == 0 ? 4 : scale) + ")";
        }
        if (Double.class.isAssignableFrom(type) || Double.TYPE == type)
        {
            return "DOUBLE";
        }
        if (Float.class.isAssignableFrom(type) || Float.TYPE == type)
        {
            return "FLOAT";
        }
        if (Long.class.isAssignableFrom(type) || Long.TYPE == type)
        {
            if (length == 0)
            {
                return "BIGINT";
            }
            return "BIGINT(" + length + ")";
        }

        if (Byte.class.isAssignableFrom(type) || Byte.TYPE == type)
        {
            return "TinyInt";
        }
        if (Byte[].class.isAssignableFrom(type))
        {
            return "LongBlob";
        }

        if (dbType.equals(ColumnDbType.VARCHAR.name()) || String.class.isAssignableFrom(type))
        {
            if (isKey && length == 0)
            {
                return "VARCHAR(100)";
            }
            return length > 0 ? "VARCHAR(" + length + ")" : "VARCHAR(255)";
        }
        return ColumnDbType.BLOB.name();
    }

    @Override
    public Class convertToObjectType(int sqlDbType)
    {
        Class clazz = TypeMapping.getClassByJdbcType(sqlDbType);
        if (clazz == null)
        {
            throw new RuntimeException("不支持此类型[" + sqlDbType + "]");
        }
        return clazz;
    }
}
