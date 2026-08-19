package com.goodyear.xiot.device.srv.base.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;
import java.util.Optional;

public class LongJsonSerializer extends JsonSerializer<Long> {
    @Override
    public void serialize(Long value, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
        String text = (value == null ? null : String.valueOf(value));
        Optional.ofNullable(text).ifPresent(e -> {
            try {
                jsonGenerator.writeString(e);
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}

