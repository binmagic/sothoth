package sothoth.tools.db.shared.algorithm;

public class OffsetTableShardingAlgorithm
{

    public static class StringSharding extends AbstractOffsetTableShardingAlgorithm<String>
    {
        public StringSharding()
        {
        }

        public StringSharding(String offset)
        {
            this(Integer.parseInt(offset));
        }

        public StringSharding(int offset)
        {
            super(offset);
        }

        @Override
        protected Long getLongValue(String value)
        {
            try
            {
                String real = value.replace("\"", "").replace("\'", "").trim();
                return Long.valueOf(real);
            }
            catch (Exception ignore)
            {

            }
            return (long)value.hashCode();
        }
    }

    public static class IntegerSharding extends AbstractOffsetTableShardingAlgorithm<Integer>
    {
        public IntegerSharding()
        {
        }

        public IntegerSharding(String offset)
        {
            this(Integer.parseInt(offset));
        }

        public IntegerSharding(int offset)
        {
            super(offset);
        }


        @Override
        protected Long getLongValue(Integer value)
        {
            return Long.valueOf(value);
        }
    }


    public static class DoubleSharding extends AbstractOffsetTableShardingAlgorithm<Double>
    {

        public DoubleSharding()
        {
        }

        public DoubleSharding(String offset)
        {
            this(Integer.parseInt(offset));
        }

        public DoubleSharding(int offset)
        {
            super(offset);
        }


        @Override
        protected Long getLongValue(Double value)
        {
            return (long)(double)value;
        }
    }

    public static class LongSharding extends AbstractOffsetTableShardingAlgorithm<Long>
    {

        public LongSharding()
        {
        }

        public LongSharding(String offset)
        {
            this(Integer.parseInt(offset));
        }

        public LongSharding(int offset)
        {
            super(offset);
        }


        @Override
        protected Long getLongValue(Long value)
        {
            return value;
        }
    }

    public static class FloatSharding extends AbstractOffsetTableShardingAlgorithm<Float>
    {

        public FloatSharding()
        {
        }

        public FloatSharding(String offset)
        {
            this(Integer.parseInt(offset));
        }

        public FloatSharding(int offset)
        {
            super(offset);
        }


        @Override
        protected Long getLongValue(Float value)
        {
            return (long)(float)value;
        }
    }

    public static class ShortSharding extends AbstractOffsetTableShardingAlgorithm<Short>
    {

        public ShortSharding()
        {
        }

        public ShortSharding(String offset)
        {
            this(Integer.parseInt(offset));
        }

        public ShortSharding(int offset)
        {
            super(offset);
        }


        @Override
        protected Long getLongValue(Short value)
        {
            return (long)(short)value;
        }
    }

}
