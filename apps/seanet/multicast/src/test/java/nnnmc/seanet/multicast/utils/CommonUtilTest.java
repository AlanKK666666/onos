package nnnmc.seanet.multicast.utils;

import junit.framework.TestCase;
import org.onlab.packet.Ip6Address;

import java.util.Random;

import static org.junit.Assert.assertArrayEquals;

public class CommonUtilTest extends TestCase {

    public void testToUnsignedInt() {
        byte data = 42;
        int result = CommonUtil.toUnsignedInt(data);
        assertEquals(42, result);

        data = -10;
        result = CommonUtil.toUnsignedInt(data);
        assertEquals(246, result);  // 256 - 10

        data = Byte.MAX_VALUE;
        result = CommonUtil.toUnsignedInt(data);
        assertEquals(127, result);

        data = Byte.MIN_VALUE;
        result = CommonUtil.toUnsignedInt(data);
        assertEquals(128, result);  // 256 + (-128)
    }

    public void testTestToUnsignedInt() {
        short data = 1000;
        int result = CommonUtil.toUnsignedInt(data);
        assertEquals(1000, result);

        data = -30000;
        result = CommonUtil.toUnsignedInt(data);
        assertEquals(35536, result);  // 65536 - 30000

        data = Short.MAX_VALUE;
        result = CommonUtil.toUnsignedInt(data);
        assertEquals(32767, result);

        data = Short.MIN_VALUE;
        result = CommonUtil.toUnsignedInt(data);
        assertEquals(32768, result);  // 65536 + (-32768)
    }

    public void testIntToByteArray() {
        int input = 1000;
        byte[] result = CommonUtil.toByteArray(input);
        byte[] expected = new byte[]{(byte) 0, (byte) 0, (byte) 3, (byte) -24};  // 1000 in bytes (big-endian)
        assertArrayEquals(expected, result);

        input = -5000;
        result = CommonUtil.toByteArray(input);
        expected = new byte[]{(byte) -1, (byte) -1, (byte) -20, (byte) 120};   // -5000 in bytes (big-endian)
        assertArrayEquals(expected, result);

        input = Integer.MAX_VALUE;
        result = CommonUtil.toByteArray(input);
        expected = new byte[]{(byte) 127, (byte) -1, (byte) -1, (byte) -1};   // Integer.MAX_VALUE in bytes (big-endian)
        assertArrayEquals(expected, result);

        input = Integer.MIN_VALUE;
        result = CommonUtil.toByteArray(input);
        expected = new byte[]{(byte) -128, (byte) 0, (byte) 0, (byte) 0};  // Integer.MIN_VALUE in bytes (big-endian)
        assertArrayEquals(expected, result);
    }

    public void testByteToBin() {
        byte input = 42;
        String result = CommonUtil.toBin(input);
        assertEquals("00101010", result);

        input = -10;
        result = CommonUtil.toBin(input);
        assertEquals("11110110", result);

        input = Byte.MAX_VALUE;
        result = CommonUtil.toBin(input);
        assertEquals("01111111", result);

        input = Byte.MIN_VALUE;
        result = CommonUtil.toBin(input);
        assertEquals("10000000", result);
    }

    public void testGetBit() {
        byte input = 42;  // 00101010 in binary
        int result = CommonUtil.getBit(input, 2);
        assertEquals(0, result);

        input = -10;  // 11110110 in binary
        result = CommonUtil.getBit(input, 5);
        assertEquals(1, result);

        input = Byte.MAX_VALUE;  // 01111111 in binary
        result = CommonUtil.getBit(input, 7);
        assertEquals(0, result);

        input = Byte.MIN_VALUE;  // 10000000 in binary
        result = CommonUtil.getBit(input, 0);
        assertEquals(0, result);

        input = 16;  // 00010000 in binary
        result = CommonUtil.getBit(input, 10);
        assertEquals(0, result);

        input = 0;
        result = CommonUtil.getBit(input, 3);
        assertEquals(0, result);
    }

    public void test_getBitRange_byte() {
        int totalLen = Byte.SIZE;
        for (byte value = Byte.MIN_VALUE; value < Byte.MAX_VALUE; value++) {
            for (int startIdx = 0; startIdx < totalLen; startIdx++) {
                byte data1 = (byte) CommonUtil.getBitRange(value, startIdx, totalLen - startIdx);
                byte data2 = (byte) CommonUtil.getBitRange(value, 0, startIdx);
                String s1 = CommonUtil.toBin(value).substring(0, totalLen - startIdx);
                String s2 = CommonUtil.toBin(value).substring(totalLen - startIdx, totalLen);

                if ("".equals(s1)) {
                    s1 = "0";
                }
                if ("".equals(s2)) {
                    s2 = "0";
                }
                byte parseData1 = (byte) Short.parseShort(s1, 2);
                byte parseData2 = (byte) Short.parseShort(s2, 2);

                if (data1 != parseData1 || data2 != parseData2) {
                    System.out.printf("data1:0x%x\t %x\r\n", data1, parseData1);
                    System.out.printf("data2:0x%x\t %x\r\n", data2, parseData2);
                    System.out.printf("value:%s, bin:%s, startIdx:%s\r\n", value, s1 + " " + s2, startIdx);
                }

                byte combineBytes = CommonUtil.combineBytes(data1, data2, totalLen - startIdx, startIdx);
                if (combineBytes != value) {
                    System.out.printf("combineBytes:%s, value:%s, bin:%s, startIdx:%s\r\n", combineBytes, value, s1 + " " + s2, startIdx);
                }

                assertEquals(parseData1, data1);
                assertEquals(parseData2, data2);
                assertEquals(value, combineBytes);
            }
        }
    }

    public void test_getBitRange_short() {
        int totalLen = Short.SIZE;
        for (short value = Short.MIN_VALUE; value < Short.MAX_VALUE; value++) {
            for (int startIdx = 0; startIdx < totalLen; startIdx++) {
                short data1 = (short) CommonUtil.getBitRange(value, startIdx, totalLen - startIdx);
                short data2 = (short) CommonUtil.getBitRange(value, 0, startIdx);
                String s1 = shortToBin(value).substring(0, totalLen - startIdx);
                String s2 = shortToBin(value).substring(totalLen - startIdx, totalLen);

                if ("".equals(s1)) {
                    s1 = "0";
                }
                if ("".equals(s2)) {
                    s2 = "0";
                }
                short parseData1 = (short) Integer.parseInt(s1, 2);
                short parseData2 = (short) Integer.parseInt(s2, 2);

                if (data1 != parseData1 || data2 != parseData2) {
                    System.out.printf("data1:0x%x\t %x\r\n", data1, parseData1);
                    System.out.printf("data2:0x%x\t %x\r\n", data2, parseData2);
                    System.out.printf("value:%s, bin:%s, startIdx:%s\r\n", value, s1 + " " + s2, startIdx);
                }

                assertEquals(parseData1, data1);
                assertEquals(parseData2, data2);
            }
        }
    }

    public void test_combine_bytes() {
        for (byte highNum = Byte.MIN_VALUE; highNum < Byte.MAX_VALUE; highNum++) {
            for (byte lowNum = Byte.MIN_VALUE; lowNum < Byte.MAX_VALUE; lowNum++) {
                for (int highBits = 0; highBits <= 8; highBits++) {
                    for (int lowBits = 0; lowBits <= 8; lowBits++) {
                        StringBuilder highBin = new StringBuilder(CommonUtil.toBin(highNum));
                        StringBuilder lowBin = new StringBuilder(CommonUtil.toBin(lowNum));

                        String oriHighBin = highBin.toString();
                        String oriLowBin = lowBin.toString();

                        highBin.append("0".repeat(8 - highBits));
                        if (highBin.length() > 8) {
                            highBin.delete(0, highBin.length() - 8);
                        }

                        if (highBits + lowBits < 8) {
                            lowBin.append("0".repeat(8 - lowBits));
                            if (lowBin.length() > 8) {
                                lowBin.delete(0, lowBin.length() - 8);
                            }
                        } else {
                            lowBin.delete(0, 8 - lowBits);
                            if ("".equals(lowBin.toString())) {
                                lowBin.append("0");
                            }
                        }
                        byte result = CommonUtil.combineBytes(highNum, lowNum, highBits, lowBits);
                        byte expected = 0;
                        expected = (byte) (Short.parseShort(highBin.toString(), 2) | Short.parseShort(lowBin.toString(), 2));
                        // expected = (byte) (((highNum & ((1 << highBits) - 1)) << (8 - highBits)) | (lowNum & ((1 << lowBits) - 1)));
                        if (result != expected) {

                            System.out.printf("%s %s \r\n", oriHighBin, oriLowBin);
                            System.out.printf("%s %s \r\n", highBin, lowBin);

                            System.out.println("Failed for highNum = " + highNum + ", lowNum = " + lowNum + ", highBits = " + highBits + ", lowBits = " + lowBits);
                            System.out.printf("Expected: %s %s \r\n ", expected, CommonUtil.toBin((byte) expected));
                            System.out.printf("Actual: %s %s\r\n", result, CommonUtil.toBin(result));
                            return;
                        }
                    }
                }
            }
        }
    }

    private static String shortToBin(short b) {
        String zero = "0000000000000000";
        String binStr = Integer.toBinaryString(b & 0xFFFF);
        if (binStr.length() < Short.SIZE) {
            binStr = zero.substring(0, Short.SIZE - binStr.length()) + binStr;
        }
        return binStr;
    }

    public void testGenDevice() {
        Ip6Address ipv6 = Ip6Address.valueOf("2001:1011:1:beef:dcfe:5769:4f0:84e0");
        String deviceId = CommonUtil.toDeviceString(ipv6.toOctets());
        assertEquals(20, deviceId.length());
        assertEquals("pof:DCFE576904F084E0".toLowerCase(), deviceId.toLowerCase());

    }

    public void testToByteArray() {
        Random random = new Random();
        short num = (short) random.nextInt();
        byte highNum = (byte) CommonUtil.getBitRange(num, 8, 8);
        byte lowNum = (byte) CommonUtil.getBitRange(num, 0, 8);

        byte[] excepted = {highNum, lowNum};
        byte[] bytes = CommonUtil.toByteArray(num);
        for (int i = 0; i < excepted.length; i++) {
            assertEquals(excepted[i], bytes[i]);
        }
    }

    public void testToHexStringWithZero() {
        // Testing conversion of zero to hex string
        String hexString = CommonUtil.toHexString(0L);
        assertEquals("0".repeat(16), hexString);
    }

    public void testToHexStringWithPositiveLong() {
        // Testing conversion of a positive long value to hex string
        long testValue = 255; // Has a known hex representation
        String hexString = CommonUtil.toHexString(testValue);
        assertEquals(Long.valueOf(testValue), Long.valueOf(hexString, 16));
    }

    public void testToHexStringWithNegativeLong() {
        // Testing conversion of a negative long value to hex string
        long testValue = Long.MIN_VALUE; // Has a known hex representation
        String hexString = CommonUtil.toHexString(testValue);
        assertEquals("8000000000000000", hexString);
    }

    public void testToHexStringWithMaxLongValue() {
        // Testing conversion of the maximum long value to hex string
        long testValue = Long.MAX_VALUE; // Has a known hex representation
        String hexString = CommonUtil.toHexString(testValue);
        assertEquals("7fffffffffffffff", hexString);
    }

    public void testToHexStringWithPowerOfTwo() {
        // Testing conversion of a power of two value to ensure correct boundary handling
        long testValue = 1L << 40; // 2^40
        String hexString = CommonUtil.toHexString(testValue);
        assertEquals(Long.valueOf(testValue), Long.valueOf(hexString, 16));
    }

    public void testToHexStringWithOne() {
        // Testing conversion of the number one to hex string
        String hexString = CommonUtil.toHexString(1);
        assertEquals("0".repeat(7) + "1", hexString);
    }

    // Additional Test: Testing a random positive number
    public void testToHexStringWithRandomPositiveNumber() {
        long testValue = 1234567890L; // Random positive number
        String hexString = CommonUtil.toHexString(testValue);
        assertEquals("0".repeat(8) + "499602d2", hexString);
    }

    // Additional Test: Testing the number just below the Long.MAX_VALUE to ensure boundary handling
    public void testToHexStringWithMaxLongValueMinusOne() {
        long testValue = Long.MAX_VALUE - 1;
        String hexString = CommonUtil.toHexString(testValue);
        assertEquals("7ffffffffffffffe", hexString);
    }
}