{
    int size = oc.popInt();
    for (int i = 0; i < size; ++i)
    {
        if (${varName}.size() > i)
        {
            ${varName}.get(i).modify(oc);
        }
        else
        {
            ${defineValue}
            ${unmarshalValue}
            ${varName}.add(v);
        }
    }
    for (int i = 0, limit = ${varName}.size() - size; i < limit; i++)
    {
        ${varName}.remove(size);
    }
}