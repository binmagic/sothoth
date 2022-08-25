package sothoth.ocean.db.meta;

import meta.common.io.Octets;

final class IntVariable extends AbstractVariable<Integer>
{
    IntVariable()
    {
        value = 0;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popInt();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new IntVariable();
    }
}
