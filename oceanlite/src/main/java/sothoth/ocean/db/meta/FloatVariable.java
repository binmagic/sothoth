package sothoth.ocean.db.meta;

import sothoth.common.Octets;

final class FloatVariable extends AbstractVariable<Float>
{
    FloatVariable()
    {
        value = 0f;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popFloat();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new FloatVariable();
    }
}
