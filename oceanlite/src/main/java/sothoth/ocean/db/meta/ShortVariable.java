package sothoth.ocean.db.meta;

import sothoth.common.Octets;

final class ShortVariable extends AbstractVariable<Short>
{
    ShortVariable()
    {
        value = (short)0;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popShort();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new ShortVariable();
    }
}
