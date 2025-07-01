package sothoth.tools.db.mysql;

import sothoth.tools.db.TableColumn;

public interface ColumnTranslator
{
    String translateColumnInCreateTable(TableColumn tableColumn);

}
