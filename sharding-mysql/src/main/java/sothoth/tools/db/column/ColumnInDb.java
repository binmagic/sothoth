package sothoth.tools.db.column;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ColumnInDb
{
    private String columnName;
    private String dataType;
    private long characterMaximumLength;
    private String characterSetName;
    private String collationName;
}
