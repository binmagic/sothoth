package oceangen.visitor;

import oceangen.types.Bean;
import oceangen.types.TypeAny;
import oceangen.types.TypeBool;
import oceangen.types.TypeByte;
import oceangen.types.TypeEnum;
import oceangen.types.TypeFloat;
import oceangen.types.TypeInt;
import oceangen.types.TypeList;
import oceangen.types.TypeLong;
import oceangen.types.TypeMap;
import oceangen.types.TypeOctets;
import oceangen.types.TypeSet;
import oceangen.types.TypeShort;
import oceangen.types.TypeString;

public interface Visitor
{
    void visit(TypeByte type);

    void visit(TypeShort type);

    void visit(TypeInt type);

    void visit(TypeLong type);

    void visit(TypeFloat type);

    void visit(TypeBool type);

    void visit(TypeString type);

    void visit(TypeOctets type);

    void visit(TypeList type);

    void visit(TypeSet type);

    void visit(TypeMap type);

    void visit(Bean type);

    void visit(TypeEnum type);

    void visit(TypeAny type);
}
