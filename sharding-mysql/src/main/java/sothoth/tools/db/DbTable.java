package sothoth.tools.db;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by admin on 2018/12/10.
 */
public class DbTable
{
    /**
     * 表名
     */
    private String tblName;

    /**
     * 索引
     */
    private List<DbIndex> indexes = new ArrayList<>();

    /**
     * 编码
     */
    private String character = "utf8";

    /**
     * 引擎
     */
    private String engine = "InnoDB";

    public String getEngine()
    {
        return engine;
    }

    public void setEngine(String engine)
    {
        this.engine = engine;
    }

    public String getCharacter()
    {
        return character;
    }

    public void setCharacter(String character)
    {
        this.character = character;
    }

    public String getTblName()
    {
        return tblName;
    }

    public void setTblName(String tblName)
    {
        this.tblName = tblName;
    }

    public List<DbIndex> getIndexes()
    {
        return indexes;
    }

    public void setIndexes(List<DbIndex> indexes)
    {
        this.indexes = indexes;
    }

    public void addIndex(DbIndex index)
    {
        this.indexes.add(index);
    }
}
