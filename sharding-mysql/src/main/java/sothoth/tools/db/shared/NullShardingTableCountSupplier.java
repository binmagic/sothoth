package sothoth.tools.db.shared;

import java.util.function.IntSupplier;

/**
 * Created by admin on 2019/5/21.
 */
public class NullShardingTableCountSupplier implements IntSupplier
{
    @Override
    public int getAsInt()
    {
        return 0;
    }
}
