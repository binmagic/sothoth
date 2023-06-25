{
    ${varName}.clear();
    for (int i = 0, size = oc.popInt(); i < size; ++i)
    {
        ${defineValue}
        ${unmarshalValue}
        ${varName}.add(v);
    }
}