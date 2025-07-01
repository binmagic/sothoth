package sothoth.tools.db;

import sothoth.tools.db.index.IndexMethod;
import sothoth.tools.db.index.IndexType;

public interface ICheckTableFunction
{
    String translateCreateTable(String tableName, TableBeanMeta tableBeanMeta);

    String translateAddColumn(String tableName, TableColumn tableColumn);

    String translateChangeColumn(String tableName, TableColumn tableColumn, String oldColumnName);

    String translateHasTable(String dbName, String tableName);

    String translateGetAllColumns(String dbName, String tableName);

    String translateGetAllIndexName(String dbName, String tableName);

    String translateGetIndex(String dbName, String tableName, String indexName);

    String translateCreateIndex(String dbName, String tableName, String indexName, IndexType indexType, IndexMethod indexMethod, String... columnName);

    String translateDropIndex(String dbName, String tableName, String indexName);

    String dropPrimaryKey(String dbName, String tableName);

    String createPrimaryKey(String dbName, String tableName, String... columnName);
}
