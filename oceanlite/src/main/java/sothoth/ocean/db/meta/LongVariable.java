package sothoth.ocean.db.meta;

import sothoth.common.Octets;

final class LongVariable extends AbstractVariable<Long>
{
    LongVariable()
    {
        value = 0L;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popLong();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new LongVariable();
    }
}
