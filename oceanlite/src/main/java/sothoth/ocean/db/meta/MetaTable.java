package sothoth.ocean.db.meta;

import sothoth.ocean.db.pagefile.HashFile;

import org.w3c.dom.Element;

import sothoth.common.Octets;

import java.util.Objects;

public final class MetaTable
{
    private Meta meta;
    private final String tableName;
    private Variable keyType;
    private Variable valueType;

    MetaTable(Element root, Meta meta)
    {
        this.meta = meta;
        tableName = root.getAttribute("name").toLowerCase();
        String key = root.getAttribute("key");
        String value = root.getAttribute("value");
        keyType = meta.createVariable(key, true);
        keyType.setName("key");
        valueType = meta.createVariable(value, true);
        valueType.setName("value");
    }

    Meta getMeta()
    {
        return meta;
    }

    public String getTableName()
    {
        return tableName;
    }

    public void transformTo(final HashFile srcFile, final HashFile dstFile, final MetaTable dstTable) throws Exception
    {
        Visitor visitor = new Visitor()
        {
            @Override
            public void visit(Variable key, Variable variable) throws Exception
            {
                key.assignTo(dstTable.keyType);
                variable.assignTo(dstTable.valueType);
                Octets ocKey = new Octets();
                dstTable.keyType.marshal(ocKey);
                Octets ocValue = new Octets();
                dstTable.valueType.marshal(ocValue);
                dstFile.put(ocKey, ocValue);
            }
        };

        traverse(srcFile, visitor);
        dstFile.setNextKey(srcFile.getNextKey());
        dstFile.flush();
    }

    public void traverse(HashFile hf, final Visitor visitor) throws Exception
    {
        HashFile.Visitor v = new HashFile.Visitor()
        {
            @Override
            public void visit(byte[] key, byte[] value) throws Exception
            {
                Octets ocKey = new Octets(key, Integer.MAX_VALUE);
                Octets ocValue = new Octets(value, Integer.MAX_VALUE);
                keyType.unmarshal(ocKey);
                if (!ocKey.isEmpty())
                {
                    throw new RuntimeException(String.format("unmarshal %s key error remain %s", tableName, ocValue.size()));
                }
                valueType.unmarshal(ocValue);
                if (!ocValue.isEmpty())
                {
                    throw new RuntimeException(String.format("unmarshal %s value error remain %s", tableName, ocValue.size()));
                }
                visitor.visit(keyType, valueType);
            }
        };

        hf.traverseByBucket(v);
    }

    public boolean compatible(MetaTable other)
    {
        if (!other.getTableName().equals(getTableName()))
        {
            return false;
        }

        if (!keyType.isSameType(other.keyType))
        {
            return false;
        }

        if (valueType.getClass() != other.valueType.getClass())
        {
            return false;
        }

        return valueType.compatible(other.valueType);
    }

    @Override
    public boolean equals(Object obj)
    {
        if (obj.getClass() != getClass())
        {
            return false;
        }

        MetaTable other = (MetaTable)obj;

        if (!keyType.isSameType(other.keyType))
        {
            return false;
        }

        if (!valueType.isSameType(other.valueType))
        {
            return false;
        }

        return true;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(meta, tableName, keyType, valueType);
    }
}
