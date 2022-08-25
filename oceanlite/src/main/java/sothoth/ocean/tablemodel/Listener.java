package sothoth.ocean.tablemodel;

import sothoth.ocean.base.Change;

public interface Listener<K, V>
{
    void onRemoved(K key);

    void onAdded(K key, V value);

    void onReplace(K key, V value);

    void onChanged(K key, V value, String fieldName, Change change);
}
