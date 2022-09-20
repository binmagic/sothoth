package sothoth.ocean.base;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Conf
{
    private int id;
    private int threadNum;
    private int flushPeriod;
    private String tablesClassName;
    private PageFileConfig pageFile;
    private MongodbConfig mongodb;
}
