{
    java.util.Set<${keyBoxingName}> keys = java.util.Collections.emptySet();
    for (int i = 0, size = oc.popInt(); i < size; ++i)
    {
        ${defineKey}
        ${unmarshalKey}
        if (${varName}.containsKey(k))
        {
            ${varName}.get(k).modify(oc);
        }
        else
        {
            ${defineValue}
            ${unmarshalValue}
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