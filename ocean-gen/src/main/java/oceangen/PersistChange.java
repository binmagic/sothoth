package oceangen;

/**
 * 转换持久化方式
 */
public enum PersistChange
{
    NO_CHANGE
    {
        @Override
        String change(String persist)
        {
            return persist;
        }
    },

    FILE_TO_MONGODB
    {
        @Override
        String change(String persist)
        {
            if (persist.equals("file"))
            {
                persist = "mongodb";
            }
            return persist;
        }
    },

    ALL_MEMORY
    {
        @Override
        String change(String persist)
        {
            if (persist.equals("file") || persist.equals("mongodb"))
            {
                persist = "memory";
            }
            return persist;
        }
    };

    abstract String change(String persist);
}
