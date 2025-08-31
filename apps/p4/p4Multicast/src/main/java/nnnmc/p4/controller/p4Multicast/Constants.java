package nnnmc.p4.controller.p4multicast;

public class Constants{
    public interface Device_DNBN {
        int Device_DN = 1;
        int Device_BN = 2;
        int Device_NOTDNBN = 3;
    }
    public interface Command {
        int ADD = 1;//set flowmetadata by mftinfo
        int REMOVE = 2;//remove flow entry
        int RESET = 3;//set flowmetadata to 0
        int INIT = 4;//not set flowmetadata
    }
    //public static int ETHTableID = 0;
    //public static int SeacastTableID_for_Ipv6 = 20;
   // public static int forwardTableId_for_Ipv6 = 60;

    //public static int UDPTableID = 11;

    public static int SEASWINFO_COLLECTION_PORT = 0xAD9E;
    public static String SEASWINFO_COLLECTION_STR = "AD9E";

    public static int SEAEP_SRCPORT = 44445;
    public static String SEAEP_SRCPORT_STR = "AD9D";

    //5g udp hello collection
    public static int UE2DN_HELLO_PORT = 0xADA0;
    public static String UE2DN_HELLO_PORT_STRING = "ADA0";

    public static String IDP_header = "01";
    public static String IDP_headerMask = "FF";

    //usedeviceip
    public static boolean ifusedeviceip = true;

}