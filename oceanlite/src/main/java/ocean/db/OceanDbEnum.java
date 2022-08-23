package ocean.db;

import ocean.db.mongodb.MongodbOceanDb;
import ocean.db.pagefile.FileOceanDb;

public enum OceanDbEnum
{
    FILE(new FileOceanDb()),
    MONGODB(new MongodbOceanDb()),
    REDIS(null);

    OceanDbEnum(OceanDb oceanDb)
    {
        this.oceanDb = oceanDb;
    }

    public OceanDb oceanDb;
}
