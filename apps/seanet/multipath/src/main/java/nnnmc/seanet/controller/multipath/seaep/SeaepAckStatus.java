package nnnmc.seanet.controller.multipath.seaep;

public interface SeaepAckStatus {
    byte statusIdle = -1;

    byte querySuccess = 1;
    byte queryFailed = 0;
    
    byte regOrUnregSuccess = 1;
    byte regOrUnregParaErr = 2;
    byte regOrUnregInterErr = 3;
    byte regOrUnregFullMem = 4;
    byte regOrUnregOtherErr = 5;
    byte unregNoNaMsg = 6;
}
