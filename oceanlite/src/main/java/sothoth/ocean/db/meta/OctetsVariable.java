package sothoth.ocean.db.meta;

import meta.common.io.Octets;

final class OctetsVariable extends AbstractVariable<Octets>
{
    OctetsVariable()
    {
        value = new Octets();
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push(value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popOctets();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new OctetsVariable();
    }
}
