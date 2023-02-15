package sothoth.test.mongodb;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TestData
{
    private int id;
    private String value;

    public TestData(int id, String value)
    {
        this.id = id;
        this.value = value;
    }
}
