package sothoth.tools.db;

/**
 * Created by admin on 2018/12/10.
 */
@SuppressWarnings("checkstyle:ClassTypeParameterName")
public class Pair<V1, V2>
{
    private V1 one;

    private V2 two;

    public Pair(V1 one, V2 two)
    {
        this.one = one;
        this.two = two;
    }

    public V1 getOne()
    {
        return one;
    }

    public void setOne(V1 one)
    {
        this.one = one;
    }

    public V2 getTwo()
    {
        return two;
    }

    public void setTwo(V2 two)
    {
        this.two = two;
    }
}
