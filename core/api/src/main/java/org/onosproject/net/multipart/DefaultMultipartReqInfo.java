package org.onosproject.net.multipart;

import org.onosproject.net.DeviceId;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class DefaultMultipartReqInfo implements MultipartReqInfo {
    private DeviceId deviceId;

    private QueryType type;

    private RequestFlag flags;

    private List<Object> body;

    public DefaultMultipartReqInfo() {
        this.type = QueryType.QUEUE;
        this.flags = RequestFlag.REPLY_ONE;
        List<Object> objects = body();
        if (objects == null || objects.isEmpty()) {
            this.body = Collections.emptyList();
        } else {
            this.body = objects.stream().map(obj -> type.getReqClass().cast(obj)).collect(Collectors.toList());
        }
    }

    public DefaultMultipartReqInfo(DeviceId deviceId) {
        this();
        this.deviceId = deviceId;
    }

    public DefaultMultipartReqInfo(DeviceId deviceId, QueryType type, RequestFlag flags, List<Object> body) {
        this.deviceId = deviceId;
        this.type = type;
        this.flags = flags;
        this.body = body;
    }

    @Override
    public DeviceId sendThrough() {
        return deviceId;
    }

    @Override
    public QueryType type() {
        return type;
    }

    @Override
    public  List<Object> body(){
        return body;
    }

    @Override
    public RequestFlag flags() {
        return flags;
    }

    public List<Object> getBody() {
        return body;
    }

    public void setBody(List<Object> body) {
        this.body = body;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    public QueryType getType() {
        return type;
    }

    public void setType(QueryType type) {
        this.type = type;
    }

    public RequestFlag getFlags() {
        return flags;
    }

    public void setFlags(RequestFlag flags) {
        this.flags = flags;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        DefaultMultipartReqInfo that = (DefaultMultipartReqInfo) o;

        if (!Objects.equals(deviceId, that.deviceId)) {
            return false;
        }
        if (type != that.type) {
            return false;
        }
        if (flags != that.flags) {
            return false;
        }
        return Objects.equals(body, that.body);
    }

    @Override
    public int hashCode() {
        int result = deviceId != null ? deviceId.hashCode() : 0;
        result = 31 * result + (type != null ? type.hashCode() : 0);
        result = 31 * result + (flags != null ? flags.hashCode() : 0);
        result = 31 * result + (body != null ? body.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "DefaultMultipartReqInfo{" +
                "deviceId=" + deviceId +
                ", type=" + type +
                ", flags=" + flags +
                ", body=" + body +
                '}';
    }
}
