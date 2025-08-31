package nnnmc.p4.controller.p4multicast;

import org.onosproject.net.DeviceId;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.p4.controller.p4multicast.SEAEPMessage;
import nnnmc.p4.controller.p4multicast.Util;
/*
 * 客户端注�?接口
 */
public class SEAEPUnRegisterTLV implements SEAEPMessage {
    public static final int TOTAL_LEN = TYPE_LEN + FLAG_LEN + EID_LEN + NA_LEN + TIMESTAMP_LEN;

    private byte type = DEREGISTER_TLV;
    public DeviceId deviceId;
    public byte[] requestIDBytes;
    public byte removeAllFlag;
    public String eid;
    public String na;
    private String timestamp;
    public byte[] timestampBytes;
    public byte tlv_value_len;
    public byte tlv_value;

    private final Logger log = LoggerFactory.getLogger(getClass());

    public SEAEPUnRegisterTLV() {

    }

    public SEAEPUnRegisterTLV(DeviceId deviceId,byte[] requestIDBytes, byte removeAllFlag, String eid, String na) {
        this.deviceId = deviceId;
        this.requestIDBytes = requestIDBytes;
        this.removeAllFlag = removeAllFlag;
        setEid(eid);
        setNa(na);
    }

    public SEAEPUnRegisterTLV(DeviceId deviceId,byte[] requestIDBytes, byte removeAllFlag, String eid, String na, byte tlv_value_len, byte tlv_value) {
        this.deviceId = deviceId;
        this.requestIDBytes = requestIDBytes;
        this.removeAllFlag = removeAllFlag;
        setEid(eid);
        setNa(na);
        this.tlv_value_len = tlv_value_len;
        this.tlv_value = tlv_value;
    }

    public void setEid(String eid) {
        if (Util.checkEid(eid)) {
            this.eid = eid;
        } else {
            log.info("set wrong eid");
        }
    }

    public void setNa(String na) {
        if (Util.checkNa(na)) {
            this.na = na;
        } else {
            log.info("set wrong na");
        }
    }

    public byte[] getTimestampBytes() {
        return timestampBytes;
    }

    public void setTimestampBytes(byte[] timestampBytes) {
        this.timestampBytes = timestampBytes;
    }

}

