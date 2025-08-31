package org.onosproject.net.multipart;

import org.onosproject.net.DeviceId;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Represents a MultipartRequest that is to be sent to network via
 * an infrastructure device.
 */
public interface MultipartReqInfo {
    DeviceId sendThrough();

    QueryType type();

    RequestFlag flags();

    List<Object> body();

    enum QueryType {
        FLOW((short)1, FlowReqBody.class),
        TABLE((short)3, TableReqBody.class),
        QUEUE((short)5, QueueReqBody.class),
        BLOCK((short)20, BlockReqBody.class);

        private final short type;

        private final Class<?> reqClass;

        QueryType(short type, Class<?> reqClass) {
            this.type = type;
            this.reqClass = reqClass;
        }

        public short getTypeValue() {
            return type;
        }

        public Class<?> getReqClass() {
            return reqClass;
        }

        public Object getBody() {
            try {
                Constructor<?> constructor = reqClass.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor.newInstance();
            } catch (NoSuchMethodException | InvocationTargetException | InstantiationException |
                     IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        public static Optional<QueryType> valueOf(short typeValue) {
            return Arrays.stream(QueryType.values()).filter(type -> type.getTypeValue() == typeValue).findFirst();
        }
    }

    enum RequestFlag {
        REPLY_ONE(0);

        private short type;

        RequestFlag(int type) {
            this.type = (short) type;
        }

        public short getTypeValue() {
            return type;
        }
    }
}
