{
    java.util.Set<${keyBoxingName}> keys = java.util.Collections.emptySet();
    for (int i = 0, size = oc.popInt(); i < size; ++i)
    {
        ${defineKey}
        ${unmarshalKey}
        ${defineValue}
        ${unmarshalValue}
        if (!java.util.Objects.equals(${varName}.get(k), v))
        {
            ${varName}.put(k, v);
        }
        keys = keys.isEmpty() ? new java.util.HashSet<>(size) : keys;
        keys.add(k);
    }
    if (${varName}.size() > keys.size())
    {
        java.util.Iterator<Map.Entry<${keyBoxingName}, ${valueBoxingName}>> iterator = ${varName}.entrySet().iterator();
        while (iterator.hasNext())
        {
            if (!keys.contains(iterator.next().getKey()))
            {
                iterator.remove();
            }
        }
    }
}