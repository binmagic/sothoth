package sothoth.ocean.repository.handler;

import java.util.Collections;
import java.util.Map;

public interface MGetResult extends Result
{
    MGetResult NULL = new NullGetResult();

    Map<Object, Object> getEntity();

    class NullGetResult implements MGetResult
    {
        @Override
        public Map<Object, Object> getEntity()
        {
            return Collections.emptyMap();
        }
    }
}
