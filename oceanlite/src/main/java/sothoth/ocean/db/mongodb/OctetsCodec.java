package sothoth.ocean.db.mongodb;

import meta.common.io.Octets;
import org.bson.BsonBinary;
import org.bson.BsonReader;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;

public class OctetsCodec implements Codec<Octets>
{
    @Override
    public Octets decode(BsonReader reader, DecoderContext decoderContext)
    {
        Octets octets = null;
        reader.readStartDocument();
        byte[] data = reader.readBinaryData("data").getData();
        octets = new Octets(data, Integer.MAX_VALUE);
        reader.readEndDocument();
        return octets;
    }

    @Override
    public void encode(BsonWriter writer, Octets value, EncoderContext encoderContext)
    {
        writer.writeStartDocument();

        writer.writeName("data");
        writer.writeBinaryData(new BsonBinary(value.getBytes()));

        writer.writeEndDocument();
    }

    @Override
    public Class<Octets> getEncoderClass()
    {
        return Octets.class;
    }
}
