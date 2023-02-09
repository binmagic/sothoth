package oceangen;

public class Range
{
    private int min;
    private int max;

    public Range(String range)
    {
        try
        {
            int index = range.indexOf('-');
            this.min = Integer.parseInt(range.substring(0, index).trim());
            this.max = Integer.parseInt(range.substring(index + 1).trim());
            if (this.max < this.min)
            {
                throw new RuntimeException();
            }
        }
        catch (Exception e)
        {
            throw new RuntimeException("wrong range format: " + range);
        }
    }

    public Range(int min, int max)
    {
        this.min = min;
        this.max = max;
    }

    public int getMin()
    {
        return this.min;
    }

    public int getMax()
    {
        return this.max;
    }

    public boolean between(int value)
    {
        return this.min <= value && this.max >= value;
    }

    public boolean intersect(Range range)
    {
        return !(this.min > range.max || this.max < range.min);
    }

    @Override
    public String toString()
    {
        return String.format("[%d, %d]", this.min, this.max);
    }
}
