package sothoth.ocean.tablemodel;

import meta.common.io.Octets;

import java.util.Collection;

public interface Storage<K, V>
{
    V get(K key);

    V getNoLock(K key);

    void set(K key, V value);

    K insert(V value);

    void put(K key, V value);

    boolean add(K key, V value);

    boolean replace(K key, V value);

    void remove(K key);

    void del(K key);

    void lock(Collection<K> keys);

    Octets marshalKey(K key);

    Octets marshalValue(V value);

    K unmarshalKey(Octets oc);

    V unmarshalValue(Octets oc);

    void flush() throws Exception;
}
