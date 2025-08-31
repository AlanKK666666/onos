package nnnmc.seanet.controller.multipath.beans;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/7/1
 * @since SeaCentralCtl 1.4.0
 **/
public enum MultipathCtlPktType {
    REQUEST((byte) 0x1),
    REPLY((byte) 0x2),
    UNDEFINED((byte) 0xff);


    private final byte code;

    MultipathCtlPktType(byte code) {
        this.code = code;
    }
    public byte getCode() {
        return code;
    }
    public static MultipathCtlPktType getMsgType(byte code) {
        if(code == 0x1){
            return MultipathCtlPktType.REQUEST;
        }else if(code == 0x2){
            return MultipathCtlPktType.REPLY;
        }
        return MultipathCtlPktType.UNDEFINED;
    }
}
