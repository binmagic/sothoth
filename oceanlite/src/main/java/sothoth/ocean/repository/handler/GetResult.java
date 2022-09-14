package sothoth.ocean.repository.handler;

public interface GetResult extends Result
{
    GetResult NULL = new NullGetResult();

    Object getEntity();

    class NullGetResult implements GetResult
    {
        @Override
        public Object getEntity()
        {
            return null;
        }
    }
}
