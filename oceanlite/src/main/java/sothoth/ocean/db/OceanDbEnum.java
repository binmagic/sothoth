package sothoth.ocean.db;

import meta.common.util.StringUtils;
import sothoth.ocean.db.mongodb.MongodbOceanDb;
import sothoth.ocean.db.pagefile.FileOceanDb;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public enum OceanDbEnum
{
    FILE(new FileOceanDb()),
    MONGODB(new MongodbOceanDb()),
    REDIS(null);

    static final Map<String, OceanDb> EXTRA_OCEAN_DB_MAP = new ConcurrentHashMap<>();

    public static void registerOceanDB(String name, OceanDb oceanDb)
    {
        String nameToUse = name.toUpperCase();
        if (EXTRA_OCEAN_DB_MAP.containsKey(nameToUse))
        {
            throw new RuntimeException("duplicate ocean db " + name);
        }
        EXTRA_OCEAN_DB_MAP.put(nameToUse, oceanDb);
    }

    public static OceanDb getOceanDb(String dbName)
    {
        for (OceanDbEnum dbEnum : OceanDbEnum.values())
        {
            if (StringUtils.equalsIgnoreCase(dbName, dbEnum.name()))
            {
                return dbEnum.getOceanDb();
            }
        }

        String dbNameToUse = dbName.toUpperCase();
        return EXTRA_OCEAN_DB_MAP.get(dbNameToUse);
    }

    OceanDbEnum(OceanDb oceanDb)
    {
        this.oceanDb = oceanDb;
    }

    OceanDb oceanDb;

    public OceanDb getOceanDb()
    {
        return oceanDb;
    }

}
