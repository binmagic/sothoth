package sothoth.ocean.repository.handler;

import java.util.Collections;
import java.util.List;

public interface MGetResult extends Result
{
    MGetResult NULL = new NullGetResult();

    List<Object> getEntity();

    class NullGetResult implements MGetResult
    {
        @Override
        public List<Object> getEntity()
        {
            return Collections.emptyList();
        }
    }
}
