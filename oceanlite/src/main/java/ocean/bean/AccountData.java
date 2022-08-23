/** 此代码由工具自动生成，请勿手动修改 */

package ocean.bean;

import ocean.base.Bean;
import ocean.base.Change;
import ocean.base.Field;
import ocean.base.Log;
import ocean.transaction.Transaction;
import ocean.transaction.log.BasicLog;

public final class AccountData extends Bean
{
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

        roleId = v;
    }

    public void setCreateTime(int v)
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
    public common.Octets marshal(common.Octets oc)
    {
        oc.push(roleId);
        oc.push(createTime);
        return oc;
    }

    @Override
    public common.Octets unmarshal(common.Octets oc)
    {
        roleId = oc.popLong();
        createTime = oc.popInt();
        return oc;
    }

    @Override
    public java.util.Map<String, Change> initChanges()
    {
        java.util.Map<String, Change> changesMap = new java.util.HashMap<>();
        changesMap.put("roleId", new ocean.base.change.BasicChange<Long>());
        changesMap.put("createTime", new ocean.base.change.BasicChange<Integer>());
        return changesMap;
    }
}
