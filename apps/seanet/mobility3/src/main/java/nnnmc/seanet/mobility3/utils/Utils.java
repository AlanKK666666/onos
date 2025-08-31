package nnnmc.seanet.mobility3.utils;

public class Utils {
    /**
     * memcmp
     */
    public static int mob_memcmp(byte[] b1, byte[] b2, int length)
    {
        int i;
        if(b1.length == 0 || b2.length == 0 ){
            return -1;
        }
        if (b1.length < length ||b2.length< length) {
            return -1;
        }
        for(i = 0; i<length; i++){
            if(b1[i] != b2[i])
                return -1;
        }
        return 0;
    }

    public static void loginfo(int level,String info){
        //System.out.print(info);
    }
}
