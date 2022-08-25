package sothoth.ocean.db.meta;

abstract class AbstractVariable<T> implements Variable
{
    protected String name;
    protected T value;

    AbstractVariable()
    {
    }

    AbstractVariable(String name)
    {
        this.name = name;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    @SuppressWarnings("unchecked")
    public <E> E getValue()
    {
        return (E)value;
    }

    @SuppressWarnings("unchecked")
    public void setValue(Object value)
    {
        this.value = (T)value;
    }

    public boolean isSameType(Variable other)
    {
        return other.getClass() == getClass();
    }

    public boolean compatible(Variable other)
    {
        return other.getClass() == getClass();
    }

    public void assignTo(Variable other)
    {
        other.setValue(value);
    }
}
