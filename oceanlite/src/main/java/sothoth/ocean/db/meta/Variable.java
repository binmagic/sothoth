package sothoth.ocean.db.meta;

import meta.common.io.Octets;

public interface Variable
{
    String getName();

    void setName(String name);

    <E> E getValue();

    void setValue(Object value);

    Octets marshal(Octets oc);

    Octets unmarshal(Octets oc);

    boolean isSameType(Variable other);

    boolean compatible(Variable other);

    void assignTo(Variable other);

    Variable dupclicate();
}
