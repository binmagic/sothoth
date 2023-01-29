package sothoth.ocean.base;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MongodbConfig
{
    private String uri;
    private String database;
    private boolean bulkWrite;
    private boolean customCodec;
}
