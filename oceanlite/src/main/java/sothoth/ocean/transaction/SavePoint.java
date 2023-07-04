package sothoth.ocean.transaction;

import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.transaction.log.BasicLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理了一些Log对象，可以增加Log，批量提交和批量回滚。 Map和List里保存的是同样的数据，使用Map便于查找，使用List便于顺序或逆序遍历
 */
final class SavePoint
{
    private final Map<Field, Log> logMap = new HashMap<>();
    private final List<Log> logList = new ArrayList<>();

    /**
     * 顺序遍历提交Log
     */
    int commit()
    {
        int count = logList.size();
        for (Log log : logList)
        {
            log.commit();
        }
        return count;
    }

    /**
     * 逆序遍历回滚Log
     */
    void rollback()
    {
        for (int i = logList.size() - 1; i >= 0; --i)
        {
            logList.get(i).rollback();
        }
    }

    Log getLog(Field field)
    {
        return logMap.get(field);
    }

    @SuppressWarnings("unchecked, rawtypes")
    boolean addLog(Field field)
    {
        if (logMap.containsKey(field))
        {
            Log log = logMap.get(field);
            if (log instanceof BasicLog)
            {
                ((BasicLog)log).merge((BasicLog)field.createLog());
            }
            return false;
        }

        Log log = field.createLog();
        if (log == null)
        {
            throw new NullPointerException();
        }
        logMap.put(field, log);
        logList.add(log);
        return true;
    }

    boolean addLog(Field field, Log log)
    {
        if (logMap.containsKey(field))
        {
            return false;
        }

        logMap.put(field, log);
        logList.add(log);
        return true;
    }
}
