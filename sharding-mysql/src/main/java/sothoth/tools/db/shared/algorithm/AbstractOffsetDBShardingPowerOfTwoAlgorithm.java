/*
 * Copyright 2016-2018 shardingsphere.io.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * </p>
 */

package sothoth.tools.db.shared.algorithm;

import com.google.common.base.Strings;
import org.apache.shardingsphere.api.sharding.standard.PreciseShardingAlgorithm;
import org.apache.shardingsphere.api.sharding.standard.PreciseShardingValue;
import sothoth.tools.db.tools.StringUtils;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * warn:每个类型对应一个算法实例
 *
 * @param <T>
 */
public abstract class AbstractOffsetDBShardingPowerOfTwoAlgorithm<T extends Comparable<?>> extends OffsetShardingAlgorithm
        implements PreciseShardingAlgorithm<T>
{
    private Map<String, String> logicNames = new ConcurrentHashMap<>();

    private Map<Integer, String> tableOrDatabaseNames = new ConcurrentHashMap<>();

    public AbstractOffsetDBShardingPowerOfTwoAlgorithm()
    {

    }

    public AbstractOffsetDBShardingPowerOfTwoAlgorithm(int offset)
    {
        super(offset);
    }

    /**
     * (longValue, count): 4     ,  3      ->       0 5     ,  3      ->       1 6     ,  3      ->       2 7     ,  3 ->       1
     * 保证每次扩容的时候只需要复制指定数据库所有表就可以了，不需要再额外迁移数据 被复制数据库id = 新的数据库id - 1 << log2Floor(新的数据库id)
     *
     * @param longValue
     * @param count
     * @return
     */
    private static int getTableOrDatabaseIndex(long longValue, int count)
    {
        int log2Ceil = 32 - Integer.numberOfLeadingZeros(count - 1);
        long valueMax = 1 << log2Ceil;
        long valueMin = 1 << (log2Ceil - 1);

        int tableOrDatabaseIndex = (int)(longValue & (valueMax - 1));
        if (tableOrDatabaseIndex >= count)
        {
            tableOrDatabaseIndex = (int)(longValue & (valueMin - 1));
        }
        return tableOrDatabaseIndex;
    }

    public static void main(String[] args)
    {
        int count = 2;

        for (int j = count; j <= 15; j++)
        {

            for (int i = 0; i < 32; i++)
            {
                System.out.println(getTableOrDatabaseIndex(i, j));
            }
            System.out.println("database change extend current is " + j);
        }

        printCopyDataIndex(count, 15);
    }

    public static int getCopyDataBaseIndex(int newIndex)
    {
        int log2Floor = 31 - Integer.numberOfLeadingZeros(newIndex);
        return newIndex - (1 << log2Floor);
    }

    public static void printCopyDataIndex(int newStartIndex, int newEndIndex)
    {
        for (int i = newStartIndex; i <= newEndIndex; i++)
        {
            System.out.println("new database is " + i + " copy data from " + getCopyDataBaseIndex(i));
        }
    }

    @Override
    public String doSharding(final Collection<String> tableOrDataBases, final PreciseShardingValue<T> shardingValue)
    {
        T t = shardingValue.getValue();
        Long longValue;
        if (t == null)
        {
            longValue = 0l;
        }
        else
        {
            longValue = getLongValue(t);
        }

        if (longValue == null)
        {
            throw new RuntimeException("null long value" + shardingValue);
        }

        if (longValue < 0)
        {
            longValue = -longValue;
        }

        // 假定所有数据库或表统一前缀，只是后面数字不同
        String firstName = tableOrDataBases.iterator().next();
        int lastDigitIndex = StringUtils.getLastDigitIndex(firstName);
        if (lastDigitIndex == -1)
        {
            if (tableOrDataBases.size() == 1)
            {
                return firstName;
            }
            else
            {
                throw new RuntimeException("database or table name is error " + tableOrDataBases);
            }
        }

        String logicName = logicNames.get(firstName);
        if (Strings.isNullOrEmpty(logicName))
        {
            logicName = firstName.substring(0, lastDigitIndex - 1);
            logicNames.putIfAbsent(firstName, logicName);
            logicName = logicNames.get(firstName);
        }

        if (getOffSet() > 0)
        {
            longValue = longValue >> getOffSet();
        }

        int count = tableOrDataBases.size();
        int tableOrDatabaseIndex = getTableOrDatabaseIndex(longValue, count);

        String tableOrDatabaseName = tableOrDatabaseNames.get(tableOrDatabaseIndex);
        if (Strings.isNullOrEmpty(tableOrDatabaseName))
        {
            tableOrDatabaseName = logicName + "_" + tableOrDatabaseIndex;
            tableOrDatabaseNames.putIfAbsent(tableOrDatabaseIndex, tableOrDatabaseName);
            tableOrDatabaseName = tableOrDatabaseNames.get(tableOrDatabaseIndex);
        }
        return tableOrDatabaseName;
    }

    protected abstract Long getLongValue(T value);
}
