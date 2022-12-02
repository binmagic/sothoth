package sothoth.ocean.db;

import sothoth.ocean.db.mongodb.MongodbOceanDb;
import sothoth.ocean.db.pagefile.FileOceanDb;

public enum OceanDbEnum
{
    FILE(new FileOceanDb()), MONGODB(new MongodbOceanDb()), REDIS(null);

    OceanDbEnum(OceanDb oceanDb)
    {
        this.oceanDb = oceanDb;
    }

    OceanDb oceanDb;

    public OceanDb getOceanDb()
    {
        return oceanDb;
    }

    public static OceanDb getOceanDb(String dbName)
    {
        return OceanDbEnum.valueOf(dbName.toUpperCase()).getOceanDb();
    }
}
