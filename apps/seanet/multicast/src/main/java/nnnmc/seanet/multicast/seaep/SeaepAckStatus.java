package nnnmc.seanet.multicast.seaep;

public interface SeaepAckStatus {
    final static byte statusIdle = -1;

    final static byte querySuccess = 1;
    final static byte queryFailed = 0;
    
    final static byte regOrUnregSuccess = 1;
    final static byte regOrUnregParaErr = 2;
    final static byte regOrUnregInterErr = 3;
    final static byte regOrUnregFullMem = 4;
    final static byte regOrUnregOtherErr = 5;
    final static byte unregNoNaMsg = 6;
}
