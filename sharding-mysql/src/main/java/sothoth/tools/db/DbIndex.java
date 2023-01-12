package sothoth.tools.db;

/**
 * Created by admin on 2018/12/10.
 */
public class DbIndex
{

    public static final String INDEX_SPLIT = "_";

    public static final String INDEX_PREFIX = "INDEX" + INDEX_SPLIT;
    /**
     * 索引名称
     */
    private String name;
    /**
     * 字段名
     */
    private String[] fields;
    /**
     * 索引类型(NORMAL, UNQION, FULLTEXT)
     */
    private IndexType indexType;
    /**
     * 索引方法(BTREE, HASH)
     */
    private IndexMethod indexMethod;
    /**
     * 备注
     */
    private String remark;

    public DbIndex()
    {

    }

    public DbIndex(String name, String[] fields, IndexType indexType, IndexMethod indexMethod, String remark)
    {
        this.name = name;
        this.fields = fields;
        this.indexType = indexType;
        this.indexMethod = indexMethod;
        this.remark = remark;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String[] getFields()
    {
        return fields;
    }

    public void setFields(String[] fields)
    {
        this.fields = fields;
    }

    public IndexType getIndexType()
    {
        return indexType;
    }

    public void setIndexType(IndexType indexType)
    {
        this.indexType = indexType;
    }

    public IndexMethod getIndexMethod()
    {
        return indexMethod;
    }

    public void setIndexMethod(IndexMethod indexMethod)
    {
        this.indexMethod = indexMethod;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }

    public enum IndexMethod
    {
        HASH,
        BTREE,
        ;
    }

    public enum IndexType
    {
        UNIQUE,
        NORMAL,
        FULLTEXT,
        ;
    }
}
