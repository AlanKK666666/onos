package nnnmc.seanet.controller.multipath.util;

import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class MultipathCommonUtil {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathCommonUtil.class);

    public static byte[] requireNotNull(byte... value) {
        if (value == null) {
            return new byte[0];
        }
        return value;
    }

    public static int toUnsignedInt(byte data) {
        return data & 0xff;
    }

    public static int toUnsignedInt(short data) {
        return data & 0xffff;
    }
    public static byte[] getLower4ByteOfLong(Long data) {
        byte[] res = new byte[4];
        ByteBuffer converter = ByteBuffer.allocate(8);
        converter.clear();
        converter.putLong(data);
        converter.getInt();
        converter.get(res);
        return res;
    }

    public static byte[] intToByteArray(int i) {
        byte[] result = new byte[2];
        result[0] = (byte)((i >> 8) & 0xFF);
        result[1] = (byte)(i & 0xFF);
        return result;
    }

    /**
     * 16进制的字符串表示转成字节数组
     *
     * @param hexString 16进制格式的字符串
     * @return 转换后的字节数组
     **/
    public static byte[] toByteArray(String hexString) {
        if (StringUtils.isBlank(hexString)) {
            return new byte[0];
        }
        hexString = hexString.trim().toLowerCase();
        final byte[] byteArray = new byte[hexString.length() / 2];
        int k = 0;
        for (int i = 0; i < byteArray.length; i++) {
            byte high = (byte) (Character.digit(hexString.charAt(k), 16) & 0xff);
            byte low = (byte) (Character.digit(hexString.charAt(k + 1), 16) & 0xff);
            byteArray[i] = (byte) (high << 4 | low);
            k += 2;
        }
        return byteArray;
    }

    /**
     * byte数组转成16进制字符串
     *
     * @param bytes byte数组
     * @return 16进制字符串
     */
    public static String toHexString(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (byte b : bytes) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }

    /**
     * 把单个字节转换成二进制字符串
     */
    public static String byteToBin(byte b) {
        String zero = "00000000";
        String binStr = Integer.toBinaryString(b & 0xFF);
        if (binStr.length() < 8) {
            binStr = zero.substring(0, 8 - binStr.length()) + binStr;
        }
        return binStr;
    }

    /**
     * 获取字节在内存中某一位的值
     *
     * @param b     指定字节数字
     * @param index 位数，0~7，从低位开始
     * @return 0/1
     */
    public static int getBit(byte b, int index) {
        if (b == 0 || index > 7) {
            return 0;
        }
        return (b >> index) & 0x1;
    }

    /**
     * 获取字节在内存中多位的值
     *
     * @param b          指定字节数字
     * @param startIndex 开始位数，0~7，从低位开始
     * @param length     长度
     * @return
     */
    public static int getBitRange(byte b, int startIndex, int length) {
        int val = 0;
        if (b == 0) {
            return val;
        }
        if (startIndex > 7 || length > 8) {
            return val;
        }
        return ((b >> startIndex) & (0xFF >> (8 - length)));
    }
    /**
     * 获取short数值中多位的值
     *
     * @param num        指定short数字
     * @param startIndex 开始位数，0~15，从低位开始
     * @param length     长度
     * @return
     */
    public static int getBitRange(short num, int startIndex, int length) {
        int size = Short.SIZE;
        int val = 0;
        if (num == 0) {
            return val;
        }
        if (startIndex > size - 1 || length > size) {
            return val;
        }
        return ((num >> startIndex) & (0xFFFF >> (size - length)));
    }

    /**
     * 将两个byte数字组合成一个字节
     *
     * @param highNum 高位的数字
     * @param lowNum  低位的数字
     * @param highBits 高位保留的位数
     * @param lowBits 低位保留的位数
     * @return 字节
     */
    public static byte combineBytes(byte highNum, byte lowNum, int highBits, int lowBits) {
        byte highMask = (byte) (0xFF << (8 - highBits));
        byte lowMask = (byte) (0xFF >> (8 - lowBits));

        return (byte) ((highNum & highMask) | (lowNum & lowMask));
    }
    /**
     * 将多个byte数字组合成一个字节
     *
     * @param bytes      需要组合的各个数字。高位在前，低位在后。
     * @param startIndex 传入的各个字节需要保留的bit的起始位置
     * @return 字节
     */
    public static byte combineBytes(byte[] bytes, int... startIndex) {
        if (bytes.length != startIndex.length) {
            return 0;
        }
        int maxSize = Byte.SIZE;
        int len = Math.min(bytes.length, maxSize);

        byte result = 0;
        for (int i = 0; i < len; i++) {
            int preIndex = i == 0 ? Byte.SIZE : startIndex[i - 1];
            int index = startIndex[i];
            int maskLen = Byte.SIZE - (preIndex - index);

            byte value = (byte) ((byte) (bytes[i] & (0xFF >> maskLen)) << index);
            result |= value;
        }
        return result;
    }
    /**
     * 合并多个字节数组到一个字节数组
     *
     * @param values 动态字节数字参数
     * @return byte[] 合并后的字节数字
     */
    public static byte[] combineBytes(byte[]... values) {
        int lengthByte = 0;
        for (byte[] bytes : values) {
            if (bytes == null || bytes.length == 0) {
                continue;
            }
            lengthByte += bytes.length;
        }
        byte[] allBytes = new byte[lengthByte];
        if (lengthByte == 0) {
            return allBytes;
        }

        int countLength = 0;
        for (byte[] b : values) {
            if (b == null || b.length == 0) {
                continue;
            }
            System.arraycopy(b, 0, allBytes, countLength, b.length);
            countLength += b.length;
        }
        return allBytes;
    }

    public static String getSha1HashCode(String str) {
        // 创建SHA-1消息摘要对象
        MessageDigest digest = null;
        try {
            digest = MessageDigest.getInstance("SHA-1");
        } catch (NoSuchAlgorithmException e) {
            LOGGER.error("get hash code error, str {}", str);
        }
        // 计算哈希值
        byte[] hashBytes = digest.digest(str.getBytes());
        // 将字节数组转换为十六进制字符串
        StringBuilder hexString = new StringBuilder();
        for (byte hashByte : hashBytes) {
            hexString.append(String.format("%02x", hashByte));
        }
        return hexString.toString();
    }

    public static String getHashCode(HashFunction hashFunction, RelayNextHop relayNextHop) {
        HashCode hashCode = hashFunction.newHasher()
                .putBytes(relayNextHop.getExtAddr().toOctets())
                .putBytes(relayNextHop.getAuxSeaId().getSeaId())
                .putByte((byte)relayNextHop.getmIra())
                .putByte((byte)relayNextHop.getEmi())
                .hash();
        return hashCode.toString();
    }

    public static long byteArrayToUnsignedInt(byte[] bytes) {
        if (bytes == null || bytes.length != 4) {
            throw new IllegalArgumentException("Byte array must be exactly 4 bytes long");
        }

        return ((long) bytes[0] & 0xFF) << 24 |
               ((long) bytes[1] & 0xFF) << 16 |
               ((long) bytes[2] & 0xFF) << 8  |
               ((long) bytes[3] & 0xFF);
    }

    /**
     * 将8字节的数组转化成无符号的64位正正整数
     *
     * @param bytes 字节数组
     * @return  正整数
     */
    public static BigInteger byteArray2Unsigned(byte[] bytes) {
        if (bytes == null || bytes.length != 8) {
            throw new IllegalArgumentException("byte array length must be 8, now length="
                    + (bytes == null ? 0 :bytes.length));
        }
        return new BigInteger(1, bytes);
    }

}
