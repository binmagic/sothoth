package sothoth.tools.db;

/**
 * Created by admin on 2018/12/10.
 */
public class DbColumn
{
    /**
     * 名称
     */
    private String name = "";

    /**
     * 数据库中类型
     */
    private String dbType = "";

    /**
     * 数据库中长度
     */
    private int length;

    /**
     * 是否能为空
     */
    private boolean nullable = true;

    /**
     * 是否为主键
     */
    private boolean isKey = false;

    /**
     * 获取或设置主键编码
     */
    private int keyNo = 0;

    /**
     * 是否是自增列
     */
    private boolean isIdentity = false;

    /**
     * 自增开始
     */
    private int identityNo = 0;

    /**
     * 是否修改列
     */
    private boolean isModify = false;

    /**
     * java中类型
     */
    private Class type;

    /**
     * 精度
     */
    private int scale;

    /**
     * 字符集
     */
    private String character = "utf8";

    private boolean isUnique = false;

    public DbColumn()
    {

    }

    public DbColumn(String name, String dbType, int length, boolean nullable, boolean isKey, int keyNo, int scale, boolean isIdentity, Class type)
    {
        this.name = name;
        this.dbType = dbType;
        this.length = length;
        this.nullable = nullable;
        this.isKey = isKey;
        this.keyNo = keyNo;
        this.scale = scale;
        this.isIdentity = isIdentity;
        this.type = type;
    }

    public int getKeyNo()
    {
        return keyNo;
    }

    public void setKeyNo(int keyNo)
    {
        this.keyNo = keyNo;
    }

    public boolean isUnique()
    {
        return isUnique;
    }

    public void setUnique(boolean unique)
    {
        isUnique = unique;
    }

    public int getScale()
    {
        return scale;
    }

    public void setScale(int scale)
    {
        this.scale = scale;
    }

    public int getIdentityNo()
    {
        return identityNo;
    }

    public void setIdentityNo(int identityNo)
    {
        this.identityNo = identityNo;
    }

    public boolean isModify()
    {
        return isModify;
    }

    public void setModify(boolean modify)
    {
        isModify = modify;
    }

    public Class getType()
    {
        return type;
    }

    public void setType(Class type)
    {
        this.type = type;
    }

    public boolean isIdentity()
    {
        return isIdentity;
    }

    public void setIdentity(boolean identity)
    {
        isIdentity = identity;
    }

    public boolean isKey()
    {
        return isKey;
    }

    public void setKey(boolean key)
    {
        isKey = key;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getDbType()
    {
        return dbType;
    }

    public void setDbType(String dbType)
    {
        this.dbType = dbType;
    }

    public int getLength()
    {
        return length;
    }

    public void setLength(int length)
    {
        this.length = length;
    }

    public boolean isNullable()
    {
        return nullable;
    }

    public void setNullable(boolean nullable)
    {
        this.nullable = nullable;
    }

    public String getCharacter()
    {
        return character;
    }

    public void setCharacter(String character)
    {
        this.character = character;
    }
}
