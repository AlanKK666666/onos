package nnnmc.seanet.common.util;

import org.apache.commons.collections.MapUtils;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.Objects;

/**
 * <pre>
 *     CommonUtil，工具类杂项
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 19:42
 * @since SeaCentralCtl 1.4.0
 */
public class CommonUtil {
    private static final Logger log = LoggerFactory.getLogger(CommonUtil.class);

    /**
     * short转为2个字节的byte数组
     *
     * @param i short value
     * @return 2 bytes array
     */
    public static byte[] shortToBytesArray(short i) {
        ByteBuffer buffer = ByteBuffer.allocate(Short.BYTES);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putShort(i);
        return buffer.array();

//        byte[] result = new byte[2];
//        result[0] = (byte) ((i >> 8) & 0xFF);
//        result[1] = (byte) (i & 0xFF);
//        return result;
    }

    /**
     * int转为byte数组，4个字节
     *
     * @param value     int value
     * @param byteOrder 字节序
     * @return byte[]
     */
    public static byte[] intToByteArray(int value, ByteOrder byteOrder) {
        ByteBuffer buffer = ByteBuffer.allocate(Integer.BYTES);
        buffer.order(byteOrder);
        buffer.putInt(value);
        return buffer.array();
    }

    /**
     * int转为byte数组,4字节,大端序
     *
     * @param value int value
     * @return byte[]
     */
    public static byte[] intToByteArray(int value) {
        return intToByteArray(value, ByteOrder.BIG_ENDIAN);
    }

    public static <T> T getValue(String key, Map<String, Object> map, Class<T> targetType) {
        if (MapUtils.isEmpty(map) || Objects.isNull(key)) {
            log.warn("map empty,key=" + key);
            return null;
        }
        Object value = map.get(key);
        if (Objects.isNull(value)) {
            log.info("map dont have this key:{}", key);
            return null;
        }
        return convertObject(value, targetType);
    }

    public static <T> T convertObject(Object obj, Class<T> targetType) {
        if (targetType.isInstance(obj)) {
            return targetType.cast(obj);
        }
        log.info("type not match from {} to {}", obj.getClass().getSimpleName(), targetType.getSimpleName());
        return null;
    }

    /**
     * get a string
     *
     * @param obj obj
     * @return string/null
     */
    public static String getStringValue(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof String) {
            return (String) obj;
        } else {
            return null;
        }
    }

    /**
     * get a Integer
     *
     * @param obj obj
     * @return Integer/null
     */
    public static Integer getIntegerValue(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof Integer) {
            return (Integer) obj;
        } else {
            return null;
        }
    }

    public static String shortToHex(int value) {

        StringBuffer sb = new StringBuffer();
        String b1 = Integer.toHexString((value >> 8) & 0xFF);
        if (b1.length() < 2) {
            sb.append(0);
        }
        sb.append(b1);
        String b0 = Integer.toHexString(value & 0xFF);
        if (b0.length() < 2) {
            sb.append(0);
        }
        sb.append(b0);

        return sb.toString();
    }

    public static String intToHex(long value) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < 4; i++) {
            String tmp = Long.toHexString((value >> ((3 - i) * 8)) & 0xFF);
            if (tmp.length() < 2) {
                sb.append(0);
            }
            sb.append(tmp);
        }
        return sb.toString();
    }

    public static String byteToHex(int value) {
        StringBuffer sb = new StringBuffer();
        String hex = Integer.toHexString(value & 0xFF);
        if (hex.length() < 2) {
            sb.append(0);
        }
        sb.append(hex);
        return sb.toString();
    }

    public static String bytesToHex(byte[] bytes) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < bytes.length; i++) {
            String hex = Integer.toHexString(bytes[i] & 0xFF);
            if (hex.length() < 2) {
                sb.append(0);
            }
            sb.append(hex);
        }
        return sb.toString();
    }

    /**
     * Creates a binary string representation of an IP prefix.
     * <p>
     * For each string, we put a extra "0" in the front. The purpose of
     * doing this is to store the default route inside InvertedRadixTree.
     *
     * @param ipPrefix the IP prefix to use
     * @return the binary string representation
     */
    public static String createBinaryString(IpPrefix ipPrefix) {
        byte[] octets = ipPrefix.address().toOctets();
        StringBuilder result = new StringBuilder(ipPrefix.prefixLength());
        result.append("0");
        for (int i = 0; i < ipPrefix.prefixLength(); i++) {
            int byteOffset = i / Byte.SIZE;
            int bitOffset = i % Byte.SIZE;
            int mask = 1 << (Byte.SIZE - 1 - bitOffset);
            byte value = octets[byteOffset];
            boolean isSet = ((value & mask) != 0);
            result.append(isSet ? "1" : "0");
        }
        return result.toString();
    }

    /**
     * <pre>
     * short类型的数组转换成字节数组，一个short两个字节
     *
     * 例：
     * input:  short[]  array = [0,1,2]
     * return: byte[]  result=[0,0,0,1,0,2]
     * </pre>
     * @param s     short数组
     * @return  字节数组
     */
    public static byte[] shorts2bytes(short[] s) {
        if (s == null || s.length == 0) {
            return new byte[0];
        }
        byte[] value = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            value[i * 2] = (byte) ((s[i] & 0xff00) >> 8);
            value[i * 2 + 1] = (byte) (s[i] & 0xff);
        }
        return value;
    }

    /**
     * 判断设备是不是pof设备
     *
     * @param deviceId  设备ID
     * @return  true-是pof设备；false-不是pof设备
     */
    public static boolean checkPof(DeviceId deviceId) {
        if(deviceId.toString().startsWith("pof")) {
            return true;
        }

        return false;
    }

    /**
     * 判断设备是不是P4设备
     *
     * @param deviceId  设备ID
     * @return  true/false
     */
    public static boolean checkP4(DeviceId deviceId) {
        if(deviceId.toString().startsWith("device")) {
            return true;
        }

        return false;
    }

}
