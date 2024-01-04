package sothoth.ocean.tablemodel;

import sothoth.ocean.base.Change;

public interface Listener<K, V>
{
    void onRemoved(K key);

    /**
     * 给中间代理库使用，新加的函数，需要用到tableName来获取tableKey的数据类型
     */
    void onRemoved(K key, String tableName);

    void onAdded(K key, V value);

    /**
     * 给中间代理库使用，新加的函数，需要用到tableName来获取tableKey的数据类型
     */
    void onAdded(K key, V value, String tableName);

    void onReplace(K key, V value);

    /**
     * 给中间代理库使用，新加的函数，需要用到tableName来获取tableKey的数据类型
     */
    void onReplace(K key, V value, String tableName);

    void onChanged(K key, V value, String fieldName, Change change);

    /**
     * 给中间代理库使用，新加的函数，需要用到tableName来获取tableKey的数据类型
     */
    void onChanged(K key, V value, String fieldName, Change change, String tableName);
}
