package sothoth.ocean.db.meta;

import meta.common.io.Octets;

final class BoolVariable extends AbstractVariable<Boolean>
{
    BoolVariable()
    {
        value = false;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popBoolean();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new BoolVariable();
    }
}
