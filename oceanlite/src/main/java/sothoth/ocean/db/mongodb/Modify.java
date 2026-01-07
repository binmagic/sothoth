package sothoth.ocean.db.mongodb;

import meta.common.io.Octets;

/**
 * 增量更新修改
 */
public interface Modify
{
    Octets modify(Octets oc);
}
