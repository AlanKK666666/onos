package nnnmc.seanet.multicast.utils;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;

public class CommonUtil {
    private static final Logger log = LoggerFactory.getLogger(CommonUtil.class);

    private static final byte[] HEX_DIGITS_LOWER = {
            (byte) '0', (byte) '1', (byte) '2', (byte) '3',
            (byte) '4', (byte) '5', (byte) '6', (byte) '7',
            (byte) '8', (byte) '9', (byte) 'a', (byte) 'b',
            (byte) 'c', (byte) 'd', (byte) 'e', (byte) 'f'
    };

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

    public static byte[] toByteArray(long value) {
        byte[] result = new byte[8];
        result[0] = (byte) ((value >> 56) & 0xFF);
        result[1] = (byte) ((value >> 48) & 0xFF);
        result[2] = (byte) ((value >> 40) & 0xFF);
        result[3] = (byte) ((value >> 32) & 0xFF);
        result[4] = (byte) ((value >> 24) & 0xFF);
        result[5] = (byte) ((value >> 16) & 0xFF);
        result[6] = (byte) ((value >> 8) & 0xFF);
        result[7] = (byte) (value & 0xFF);
        return result;
    }

    public static byte[] toByteArray(int value) {
        byte[] result = new byte[4];
        result[0] = (byte) ((value >> 24) & 0xFF);
        result[1] = (byte) ((value >> 16) & 0xFF);
        result[2] = (byte) ((value >> 8) & 0xFF);
        result[3] = (byte) (value & 0xFF);
        return result;
    }

    public static byte[] toByteArray(short value) {
        byte[] result = new byte[2];
        result[0] = (byte) ((value >> 8) & 0xFF);
        result[1] = (byte) ((value) & 0xFF);
        return result;
    }

    public static byte[] unsignedShortToBytes(int value) {
        if (value < 0 || value > 0xFFFF) {
            throw new IllegalArgumentException("value < 0 || value > 0xFFFF");
        }
        return toByteArray((short) value);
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
        byte[] hexChars = new byte[bytes.length * 2];

        for (int i = 0; i < bytes.length; i++) {
            int b = bytes[i] & 0xFF;
            hexChars[i * 2] = HEX_DIGITS_LOWER[b >>> 4];
            hexChars[i * 2 + 1] = HEX_DIGITS_LOWER[b & 0x0F];
        }

        return new String(hexChars, StandardCharsets.UTF_8);
    }

    public static String toHexString(int value) {
        return toHexString(toByteArray(value));
    }

    public static String toHexString(long value) {
        return toHexString(toByteArray(value));
    }

    /**
     * 把单个字节转换成二进制字符串
     */
    public static String toBin(byte b) {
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
     * @param num        指定字节数字
     * @param startIndex 开始位数，0~7，从低位开始
     * @param length     长度
     * @return
     */
    public static int getBitRange(byte num, int startIndex, int length) {
        int size = Byte.SIZE;
        int val = 0;
        if (num == 0) {
            return val;
        }
        if (startIndex > size - 1 || length > size) {
            return val;
        }
        return ((num >> startIndex) & (0xFF >> (size - length)));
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
     * @param highNum  高位的数字
     * @param lowNum   低位的数字
     * @param highBits 高位保留的位数 (从低位开始)
     * @param lowBits  低位保留的位数 (从低位开始)
     * @return 字节
     */
    public static byte combineBytes(byte highNum, byte lowNum, int highBits, int lowBits) {
        byte highMask = (byte) (0xFF >> (8 - highBits));
        byte lowMask = (byte) (0xFF >> (8 - lowBits));

        int highValue = (highNum & highMask) << (8 - highBits);
        int lowValue = lowNum & lowMask;

        // 不足8bit的 低位数向左移
        if (highBits + lowBits < 8) {
            lowValue <<= (8 - lowBits);
        }
        return (byte) (highValue | lowValue);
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

    public static String toDeviceString(byte[] ipv6Address){
        String last16Bytes = getLast16Bytes(ipv6Address);
        return  "pof:" + last16Bytes;
    }

    public static String getLast16Bytes(byte[] ipv6Address) {
        if (ipv6Address == null || ipv6Address.length != 16) {
            throw new IllegalArgumentException("Invalid IPv6 address byte array length");
        }
        byte[] bytes = new byte[8];
        System.arraycopy(ipv6Address, 8, bytes, 0, 8);
        return toHexString(bytes);
    }

    public static int getMaxUnsignedValueForBytes(int byteCount) {
        if (byteCount <= 0 || byteCount > 4) {
            throw new IllegalArgumentException("byteCount <= 0 || byteCount > 4");
        }
        return (int) ((1L << (byteCount * 8)) - 1);
    }

    public static int toUnsignedShort(byte[] bytes) {
        if (bytes == null || bytes.length != 2) {
            throw new IllegalArgumentException("Byte array must be non-null and of length 2");
        }
        return ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
    }
}
