/**
 * 此代码由工具自动生成，请勿手动修改
 */

package sothoth.test.ocean.bean;

import meta.common.io.Octets;
import sothoth.ocean.Procedure;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Change;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.change.BasicChange;
import sothoth.ocean.transaction.Transaction;
import sothoth.ocean.transaction.log.BasicLog;

public final class AccountData extends Bean
{
    private String _id;
    private long roleId;
    private int createTime;

    public AccountData()
    {
    }

    public AccountData(Bean parent, String fieldName, Object extra)
    {
        super(parent, fieldName, extra);
    }

    public AccountData(AccountData data, Bean parent, String fieldName, Object extra)
    {
        super(parent, fieldName, extra);
        assign(data);
    }

    public String get_id()
    {
        return _id;
    }

    public void set_id(String id)
    {
        this._id = id;
    }

    public long getRoleId()
    {
        return roleId;
    }

    public int getCreateTime()
    {
        return createTime;
    }

    public void setRoleId(long v)
    {
        if (Procedure.isInProcedure())
        {
            Transaction.current().addLog(new Field(this, "roleId")
            {
                @Override
                public Log createLog()
                {
                    return new BasicLog<Long>(this, roleId)
                    {
                        @Override
                        public void rollback()
                        {
                            roleId = old;
                        }
                    };
                }
            });
        }
        roleId = v;
    }

    public void setCreateTime(int v)
    {
        if (Procedure.isInProcedure())
        {
            Transaction.current().addLog(new Field(this, "createTime")
            {
                @Override
                public Log createLog()
                {
                    return new BasicLog<Integer>(this, createTime)
                    {
                        @Override
                        public void rollback()
                        {
                            createTime = old;
                        }
                    };
                }
            });
        }
        createTime = v;
    }

    @Override
    public AccountData copy()
    {
        AccountData copy = new AccountData();
        return copy.assign(this);
    }

    public AccountData assign(AccountData data)
    {
        roleId = data.roleId;
        createTime = data.createTime;
        return this;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        oc.push(roleId);
        oc.push(createTime);
        return oc;
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        roleId = oc.popLong();
        createTime = oc.popInt();
        return oc;
    }

    @Override
    public java.util.Map<String, Change> initChanges()
    {
        java.util.Map<String, Change> changesMap = new java.util.HashMap<>();
        changesMap.put("roleId", new BasicChange<Long>());
        changesMap.put("createTime", new BasicChange<Integer>());
        return changesMap;
    }
}
