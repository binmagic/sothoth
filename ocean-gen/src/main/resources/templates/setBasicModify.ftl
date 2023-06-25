{
    java.util.Set<${boxingName}> s = java.util.Collections.emptySet();
    for (int i = 0, size = oc.popInt(); i < size; ++i)
    {
        ${defineValue}
        ${unmarshalValue}
        if (!${varName}.contains(v))
        {
            ${varName}.add(v);
        }
        s = s.isEmpty() ? new java.util.HashSet<>(size) : s;
        s.add(v);
    }
    if (${varName}.size() > s.size())
    {
        java.util.Iterator<${boxingName}> iterator = ${varName}.iterator();
        while (iterator.hasNext())
        {
            if (!s.contains(iterator.next()))
            {
                iterator.remove();
            }
        }
    }
}