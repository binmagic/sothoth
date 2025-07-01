package sothoth.tools.db.mysql;

import sothoth.tools.db.ICheckTableFunction;
import sothoth.tools.db.TableBeanMeta;
import sothoth.tools.db.TableColumn;
import sothoth.tools.db.column.ColumnType;
import sothoth.tools.db.index.IndexMethod;
import sothoth.tools.db.index.IndexType;
import sothoth.tools.db.mysql.impl.IntegerTranslator;
import sothoth.tools.db.mysql.impl.SimpleTranslator;
import sothoth.tools.db.mysql.impl.StringTranslator;
import sothoth.tools.db.mysql.impl.VarcharTranslator;

import java.util.EnumMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static sothoth.tools.db.GrammarConstant.ADD;
import static sothoth.tools.db.GrammarConstant.ALTER;
import static sothoth.tools.db.GrammarConstant.BACKTICK;
import static sothoth.tools.db.GrammarConstant.CHANGE;
import static sothoth.tools.db.GrammarConstant.CHARACTER;
import static sothoth.tools.db.GrammarConstant.COLUMN;
import static sothoth.tools.db.GrammarConstant.COMMA;
import static sothoth.tools.db.GrammarConstant.CREATE;
import static sothoth.tools.db.GrammarConstant.DEFAULT;
import static sothoth.tools.db.GrammarConstant.ENGINE;
import static sothoth.tools.db.GrammarConstant.EQUAL_SIGN;
import static sothoth.tools.db.GrammarConstant.INDEX;
import static sothoth.tools.db.GrammarConstant.KEY;
import static sothoth.tools.db.GrammarConstant.LEFT_PARENTHESIS_SYMBOL;
import static sothoth.tools.db.GrammarConstant.ON;
import static sothoth.tools.db.GrammarConstant.PRIMARY;
import static sothoth.tools.db.GrammarConstant.RIGHT_PARENTHESIS_SYMBOL;
import static sothoth.tools.db.GrammarConstant.SEMICOLON;
import static sothoth.tools.db.GrammarConstant.SET;
import static sothoth.tools.db.GrammarConstant.SPACE;
import static sothoth.tools.db.GrammarConstant.TABLE;
import static sothoth.tools.db.GrammarConstant.UNIQUE;
import static sothoth.tools.db.GrammarConstant.USING;

public class MysqlTranslator implements ICheckTableFunction, ColumnTranslator
{
    private final EnumMap<ColumnType, ColumnTranslator> columnTranslators = new EnumMap<>(ColumnType.class);

    public MysqlTranslator()
    {
        registerColumnTranslator(new VarcharTranslator(), ColumnType.VARCHAR);
        registerColumnTranslator(
            new IntegerTranslator(),
            ColumnType.INT,
            ColumnType.BIGINT,
            ColumnType.BIT,
            ColumnType.SMALLINT,
            ColumnType.TINYINT,
            ColumnType.MEDIUMINT
        );
        registerColumnTranslator(
            new StringTranslator(),
            ColumnType.LONGTEXT,
            ColumnType.TEXT,
            ColumnType.MEDIUMTEXT,
            ColumnType.TINYTEXT
        );
        registerColumnTranslator(new SimpleTranslator(),
            ColumnType.DATETIME,
            ColumnType.DOUBLE,
            ColumnType.DECIMAL,
            ColumnType.FLOAT,
            ColumnType.LONGBLOB
        );
    }

    private void registerColumnTranslator(ColumnTranslator translator, ColumnType... types)
    {
        for (ColumnType type : types)
        {
            if (columnTranslators.containsKey(type))
            {
                throw new IllegalStateException("不允许重复注册ColumnTranslator:" + type);
            }
            columnTranslators.put(type, translator);
        }
    }

    @Override
    public String translateCreateTable(String tableName, TableBeanMeta tableBeanMeta)
    {
        final StringBuilder sb = new StringBuilder(1024);
        sb.append(CREATE).append(SPACE)
            .append(TABLE).append(SPACE)
            .append(BACKTICK).append(tableName).append(BACKTICK)
            .append(LEFT_PARENTHESIS_SYMBOL).append(System.lineSeparator());
        String fields = tableBeanMeta.getNameAndColumn().values().stream().map(this::translateColumnInCreateTable)
            .collect(Collectors.joining(COMMA + System.lineSeparator()));
        sb.append(fields);
        if (!tableBeanMeta.getPrimaryKeyFields().isEmpty())
        {
            sb.append(COMMA).append(System.lineSeparator());
            String primaryKeyFields = tableBeanMeta.getPrimaryKeyFields().stream()
                .map(field -> BACKTICK + field + BACKTICK)
                .collect(Collectors.joining(COMMA, LEFT_PARENTHESIS_SYMBOL, RIGHT_PARENTHESIS_SYMBOL));
            sb.append(PRIMARY).append(SPACE).append(KEY)
                .append(primaryKeyFields);
        }
        sb.append(System.lineSeparator());
        sb.append(RIGHT_PARENTHESIS_SYMBOL).append(SPACE)
            .append(ENGINE).append(EQUAL_SIGN).append(tableBeanMeta.getEngine()).append(SPACE)
            .append(DEFAULT).append(SPACE)
            .append(CHARACTER).append(SPACE)
            .append(SET).append(SPACE)
            .append(tableBeanMeta.getCharacterSet()).append(SPACE)
            .append(SEMICOLON);
        return sb.toString();
    }

    @Override
    public String translateHasTable(String dbName, String tableName)
    {
        return String.format("SELECT count(1) FROM information_schema.TABLES where TABLE_SCHEMA = '%s' and TABLE_NAME = '%s';", dbName, tableName);
    }

    @Override
    public String translateColumnInCreateTable(TableColumn tableColumn)
    {
        ColumnTranslator columnTranslator = columnTranslators.get(tableColumn.getType());
        if (columnTranslator == null)
        {
            throw new RuntimeException(
                String.format("not support column type:%s,class:%s,column name:%s",
                    tableColumn.getType(),
                    tableColumn.getTableBeanMeta().getBeanClass(),
                    tableColumn.getName()));
        }
        return columnTranslator.translateColumnInCreateTable(tableColumn);
    }

    @Override
    public String translateGetAllColumns(String dbName, String tableName)
    {
        return String.format("SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, CHARACTER_SET_NAME, COLLATION_NAME "
            + "FROM information_schema.COLUMNS "
            + "WHERE TABLE_SCHEMA = '%s' "
            + "AND TABLE_NAME = '%s'", dbName, tableName);
    }

    @Override
    public String translateGetAllIndexName(String dbName, String tableName)
    {
        return String.format("SELECT distinct INDEX_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = '%s' AND TABLE_NAME = '%s'", dbName, tableName);
    }

    @Override
    public String translateGetIndex(String dbName, String tableName, String indexName)
    {
        return String.format("SELECT COLUMN_NAME,NON_UNIQUE,INDEX_TYPE FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = '%s' AND TABLE_NAME = '%s' and INDEX_NAME = '%s' ORDER BY SEQ_IN_INDEX ASC",
            dbName, tableName, indexName);
    }

    @Override
    public String translateAddColumn(String tableName, TableColumn tableColumn)
    {
        return Stream.of(ALTER, TABLE, tableName, ADD, COLUMN, translateColumnInCreateTable(tableColumn))
            .collect(Collectors.joining(SPACE, SPACE, SPACE));
    }

    @Override
    public String translateChangeColumn(String tableName, TableColumn tableColumn, String oldColumnName)
    {
        return Stream.of(ALTER, TABLE, tableName, CHANGE, COLUMN, oldColumnName,
                translateColumnInCreateTable(tableColumn))
            .collect(Collectors.joining(SPACE, SPACE, SPACE));
    }

    @Override
    public String translateCreateIndex(String dbName, String tableName, String indexName, IndexType indexType, IndexMethod indexMethod, String... columnName)
    {
        StringBuilder sb = new StringBuilder(256);
        sb.append(CREATE).append(SPACE);
        if (indexType == IndexType.UNIQUE)
        {
            sb.append(UNIQUE).append(SPACE);
        }
        sb.append(INDEX).append(SPACE)
            .append(indexName).append(SPACE)
            .append(ON).append(SPACE)
            .append(tableName)
            .append(LEFT_PARENTHESIS_SYMBOL)
            .append(String.join(COMMA, columnName))
            .append(RIGHT_PARENTHESIS_SYMBOL).append(SPACE)
            .append(USING).append(SPACE)
            .append(indexMethod);
        return sb.toString();
    }

    @Override
    public String translateDropIndex(String dbName, String tableName, String indexName)
    {
        return String.format("ALTER TABLE %s DROP INDEX %s;", tableName, indexName);
    }

    @Override
    public String dropPrimaryKey(String dbName, String tableName)
    {
        return String.format("ALTER TABLE %s DROP PRIMARY KEY;", tableName);
    }

    @Override
    public String createPrimaryKey(String dbName, String tableName, String... columnName)
    {
        return String.format("ALTER TABLE %s ADD PRIMARY KEY (%s);", tableName, String.join(",", columnName));
    }

}
