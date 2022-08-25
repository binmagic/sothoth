package sothoth.test.procedure;

public enum ResultEnum
{
    REAL
            {
                public boolean getResult(boolean result)
                {
                    return result;
                }
            },
    FALSE
            {
                public boolean getResult(boolean result)
                {
                    return false;
                }
            },
    TRUE
            {
                public boolean getResult(boolean result)
                {
                    return true;
                }
            };

    public abstract boolean getResult(boolean result);
}
