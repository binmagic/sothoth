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

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public void setName(String name)
    {
        this.name = name;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <E> E getValue()
    {
        return (E)value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setValue(Object value)
    {
        this.value = (T)value;
    }

    @Override
    public boolean isSameType(Variable other)
    {
        return other.getClass() == getClass();
    }

    @Override
    public boolean compatible(Variable other)
    {
        return other.getClass() == getClass();
    }

    @Override
    public void assignTo(Variable other)
    {
        other.setValue(value);
    }
}
