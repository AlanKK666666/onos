package nnnmc.seanet.highrel.util;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;

/**
 * @author fany
 * @since 2023/11/23
 */
public final class ByteUtil {
    public static byte[] longToBytes(long data) {
        byte[] res = new byte[8];
        for (int i = 0; i < res.length; i++) {
            res[i] = (byte) (data >> 8 * i);
        }
        return res;
    }


    public static long bytesToLong(byte[] args) {
        if (args == null || args.length != 8) {
            throw (new NullPointerException("非法集合或集合为空！"));
        }

        long res = 0;
        for (int i = args.length - 1; i >= 0; i--) {
            res = (res << 8) | (args[i] & 0xff);
        }
        return res;
    }

    public static byte[] integerToBytes(int data) {
        byte[] res = new byte[4];
        for (int i = 0; i < res.length; i++) {
            res[i] = (byte) (data >> 8 * i);
        }
        return res;
    }

    public static int bytesToInteger(byte[] args) {
        if (args == null || args.length != 4) {
            throw (new NullPointerException("非法集合或集合为空！"));
        }

        int res = 0;
        for (int i = args.length - 1; i >= 0; i--) {
            res = (res << 8) | (args[i] & 0xff);
        }
        return res;
    }

    public static short[] byteToShort(byte[] data) {
        short[] shortValue = new short[data.length / 2];
        for (int i = 0; i < shortValue.length; i++) {
            shortValue[i] = (short) ((data[i * 2] & 0xff) | ((data[i * 2 + 1] & 0xff) << 8));
        }
        return shortValue;
    }


    public static byte[] shortToByte(short data) {
        byte[] byteValue = new byte[2];
        byteValue[0] = (byte) (data & 0xff);
        byteValue[1] = (byte) ((data & 0xff00) >> 8);
        return byteValue;
    }

    public static byte[] objectToByteArray(Object obj) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(obj);
            return bos.toByteArray();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static String formatIPv6Address(byte[] ipv6Bytes) {
        return String.format("%02x%02x:%02x%02x:%02x%02x:%02x%02x:%02x%02x:%02x%02x:%02x%02x:%02x%02x",
                ipv6Bytes[0], ipv6Bytes[1], ipv6Bytes[2], ipv6Bytes[3],
                ipv6Bytes[4], ipv6Bytes[5], ipv6Bytes[6], ipv6Bytes[7],
                ipv6Bytes[8], ipv6Bytes[9], ipv6Bytes[10], ipv6Bytes[11],
                ipv6Bytes[12], ipv6Bytes[13], ipv6Bytes[14], ipv6Bytes[15]);
    }

}
