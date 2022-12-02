package sothoth.ocean.base;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class Conf
{
    private int id;
    private int threadNum;
    private int flushPeriod;
    private List<String> oceanDbs;
    private String tablesClassName;
    private PageFileConfig pageFile;
    private MongodbConfig mongodb;
}
