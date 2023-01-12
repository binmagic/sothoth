package sothoth.tools.db.model;

import sothoth.tools.db.DbColumn;
import sothoth.tools.db.DbProvider;
import sothoth.tools.db.annotation.Table;
import sothoth.tools.db.tools.ClassUtils;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Created by admin on 2018/12/10.
 */
public class ModelMetaMapper
{
    private static Map<String, ModelMeta> metas = new HashMap<>();

    private static Map<String, Set<String>> checkedTables = new HashMap();

    public static Collection<ModelMeta> getAllModelMeta()
    {
        return metas.values();
    }

    public static ModelMeta getModelMeta(Class model)
    {
        if (!metas.containsKey(model.getName()))
        {
            ModelMeta meta = ModelMeta.parse(model);
            metas.put(model.getName(), meta);
        }
        return metas.get(model.getName());
    }

    public static void initMetas(Class<?>... modelClasses)
    {
        for (Class clazz : modelClasses)
        {
            getModelMeta(clazz);
        }
    }

    public static void initMetas(Collection<Class<?>> modelClasses)
    {
        for (Class clazz : modelClasses)
        {
            getModelMeta(clazz);
        }
    }

    public static void initMetasByPackage(String packageName)
    {
        List<Class<?>> classes = ClassUtils.getClassesWithAnnotationFromPackage(packageName, Table.class);
        initMetas(classes);
    }


    public static void checkTableMeta(DbProvider provider, ModelMeta modelMeta, String tableName) throws SQLException
    {
        if (!checkedTables.containsKey(provider.getDbName()))
        {
            checkedTables.put(provider.getDbName(), new HashSet<>());
        }

        if (checkedTables.get(provider.getDbName()).contains(tableName))
        {
            return;
        }

        List<DbColumn> columns = new ArrayList();
        //判断表是否存在，不存在则创建
        if (!provider.checkTable(tableName, columns))
        {
            provider.createTable(modelMeta, tableName);
            provider.createIndex(tableName, modelMeta.getTable().getIndexes());
        }
        else
        {
            //存在判断字段是否有变化
            modifyTable(provider, modelMeta, tableName, columns);
        }

        checkedTables.get(provider.getDbName()).add(tableName);
    }

    public static void modifyTable(DbProvider provider, ModelMeta meta, String tableName, List<DbColumn> columns) throws SQLException
    {

        List<DbColumn> _addColumns = new ArrayList<>();
        List<DbColumn> _primaryColumns = new ArrayList<>();
        for (DbColumn column : meta.getDbColumns())
        {

            Optional<DbColumn> op = columns.stream().filter(c -> column.getName().toUpperCase().equals(c.getName().toUpperCase())).findAny();
            DbColumn dbColumn = op.isPresent() ? op.get() : null;
            if (dbColumn == null)
            {
                _addColumns.add(column);
            }
            else
            {
                boolean isChange = false;
                Class fieldType = column.getType();
                if ((column.getDbType().equals(ColumnDbType.VARCHAR.name()) && !String.class.isAssignableFrom(fieldType))
                            //  TODO bigint jdbc 获取长度有问题
                            || (column.getLength() > 0 && column.getLength() != dbColumn.getLength() && !dbColumn.getDbType().equals("BIGINT")) || (
                        !column.getDbType().equals(ColumnDbType.VARCHAR.name()) && !column.getDbType().equals(ColumnDbType.TEXT.name()) && !column.getDbType()
                                                                                                                                                    .equals(ColumnDbType.LONGTEXT
                                                                                                                                                                    .name())
                                && (String.class.isAssignableFrom(dbColumn.getType()) || dbColumn.getDbType().startsWith(ColumnDbType.VARCHAR.name())
                                            || column.getDbType().startsWith(ColumnDbType.LONGTEXT.name()) || column.getDbType()
                                                                                                                      .startsWith(ColumnDbType.TEXT.name()))))
                {
                    isChange = true;
                }
                else if ((BigDecimal.class.isAssignableFrom(dbColumn.getType()) && column.getScale() > 0 && dbColumn.getScale() != column.getScale()))
                {
                    isChange = true;
                }
                else if ((Short.class.isAssignableFrom(fieldType) || fieldType == Short.TYPE) && (!Short.class.isAssignableFrom(dbColumn.getType())
                                                                                                          && dbColumn.getType() != Short.TYPE))
                {
                    isChange = true;
                }
                else if ((Integer.class.isAssignableFrom(fieldType) || fieldType == Integer.TYPE) && (!Integer.class.isAssignableFrom(dbColumn.getType())
                                                                                                              && dbColumn.getType() != Integer.TYPE))
                {
                    isChange = true;
                }
                else if ((Long.class.isAssignableFrom(fieldType) || fieldType == Long.TYPE) && (!Long.class.isAssignableFrom(dbColumn.getType())
                                                                                                        && dbColumn.getType() != Long.TYPE))
                {
                    isChange = true;
                }
                else if (String.class.isAssignableFrom(fieldType) && column.getLength() > 0 && dbColumn.getLength() != column.getLength())
                {
                    isChange = true;
                }
                else if ((column.isKey() && !dbColumn.isKey()) || (!column.isKey() && dbColumn.isKey()))
                {
                    isChange = true;
                }
                else if (!column.getDbType().equals(dbColumn.getDbType()))
                {
                    isChange = true;
                }
                //				else if(!column.getCharacter().equals(dbColumn.getCharacter()))
                //				{
                //					isChange = true;
                //				}
                if (isChange)
                {
                    dbColumn.setModify(true);
                    dbColumn.setDbType(column.getDbType());
                    dbColumn.setLength(column.getLength());
                    dbColumn.setType(column.getType());
                    dbColumn.setScale(column.getScale());
                    dbColumn.setNullable(column.isNullable());
                    dbColumn.setKey(column.isKey());
                    dbColumn.setIdentity(column.isIdentity());
                    dbColumn.setIdentityNo(column.getIdentityNo());
                    dbColumn.setCharacter(column.getCharacter());
                    _addColumns.add(dbColumn);
                }

                if (dbColumn.isKey())
                {
                    _primaryColumns.add(dbColumn);
                }
            }
        }

        if (_addColumns.size() > 0)
        {
            provider.createColumn(tableName, _addColumns, _primaryColumns);
        }
    }

}
