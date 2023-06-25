{
    int size = oc.popInt();
    for (int i = 0; i < size; ++i)
    {
        ${defineValue}
        ${unmarshalValue}
        if (${varName}.size() > i)
        {
            if (!${varName}.get(i).equals(v))
            {
                ${varName}.set(i, v);
            }
        }
        else
        {
            ${varName}.add(v);
        }
    }
    for (int i = 0, limit = ${varName}.size() - size; i < limit; i++)
    {
        ${varName}.remove(size);
    }
}