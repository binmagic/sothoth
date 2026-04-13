package sothoth.ocean.db;

import com.mongodb.client.MongoDatabase;
import org.apache.commons.collections4.trie.PatriciaTrie;
import sothoth.ocean.base.DbState;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public interface Mongodb extends OceanDb
{
    long getNextKey(String tableName);

    <K, V> V find(String name, String keyName, K key, Class<V> clazz);

    void setNextKey(String tableName, long flushingNextKey);

    void remove(String tableName, String keyName, Object key);

    void put(String tableName, String keyName, Object key, Object value, DbState dbState, PatriciaTrie<Object> changedFields, long lastUptime);

    void flushHotKeysV1(String tableName, List<Object> hotKeys);

    <K, V> void flushHotKeysV2(String tableName, ConcurrentHashMap<K, Long> key2changeTime, Class<V> valueClass);

    <V> Set<Object> loadHotKeysV2(String tableName, Class<V> valueClass);

    Set<?> loadHotKeysV1(String tableName);

    MongoDatabase getDatabase();

    @SuppressWarnings("checkstyle:MethodTypeParameterName")
    <K1, K2, V> Map<K2, V> traverseByFirstKey(String name, String firstKeyName, Object firstKey, Class<V> clazz);

    <V> List<V> findAllBeanNoLock(String name, Class<V> clazz);

    <K, V> Map<K, V> findAllPrimitiveNoLock(String name, Class<K> key, Class<V> clazz);

    CacheAssist getCacheAssist();
}

