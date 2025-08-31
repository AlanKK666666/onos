package nnnmc.seanet.tempflowrule.util;

/**
 * @author puhaiyang
 * @since 2022/12/5 11:38
 * ByteUtil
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

}
