package sothoth.ocean.db.meta;

import sothoth.common.Octets;

final class ByteVariable extends AbstractVariable<Byte>
{
    ByteVariable()
    {
        value = (byte)0;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        return oc.push((byte)value);
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value = oc.popByte();
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        return new ByteVariable();
    }
}
