package sothoth.ocean.db.mongodb.value;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Value<K, V>
{
    private K id;
    private V value;

    public Value()
    {
    }

    public Value(K id, V value)
    {
        this.id = id;
        this.value = value;
    }
}
