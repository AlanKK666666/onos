package nnnmc.seanet.utils.net;

/**
 * @author puhaiyang
 * 2024/6/24 16:12:13
 */
public class IpNetTools {
    private IpNetTools(){}

    /**
     * getMcastMAC
     *
     * @param addressArray addressArray
     * @return byte[]
     */
    public static byte[] getMcastMAC(byte[] addressArray) {
        byte[] address = new byte[6];
        address[0] = 0x33;
        address[1] = 0x33;
        address[2] = (byte) 0xFF;
        address[3] = addressArray[addressArray.length - 3];
        address[4] = addressArray[addressArray.length - 2];
        address[5] = addressArray[addressArray.length - 1];

        return address;
    }
}
