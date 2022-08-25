package sothoth.ocean.db.meta;

import meta.common.io.Octets;

final class StringVariable extends AbstractVariable<String>
{
    StringVariable()
    {
        value = "";
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popString();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new StringVariable();
    }
}
