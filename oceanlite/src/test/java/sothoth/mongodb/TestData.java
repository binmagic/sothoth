package sothoth.mongodb;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TestData
{
    private int oceanReKey;
    private String value;

    public TestData(int oceanReKey, String value)
    {
        this.oceanReKey = oceanReKey;
        this.value = value;
    }
}
