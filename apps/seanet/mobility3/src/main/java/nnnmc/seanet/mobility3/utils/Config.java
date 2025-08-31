package nnnmc.seanet.mobility3.utils;

public interface Config {
    int MOB_EVT_TIMEOUT = 90000;//5s  chenjun
    int MOB_HASH_ENTRY_TIMEOUT = 1200000;//1200s //30*60*1000;//30 min
    int M2_ACK_WAIT_TIMEOUT = 500;//500ms
    int SEAEP_MAX_TIMEOUT = 100;//50ms
    int SEAEP_INTERVAL_TIME = 10;//10ms
    int SEAEP_DELAY_PARAMETER = 1;//1->10ms delay 1对应是10ms
    int CN_DELAY_TIME = 2;//2ms
    int CN_ACK_WAIT_TIMEOUT = 10;//10ms
    int MAX_CN_TIMES = 5;//5次
    int M1_SENT_ENTRY_TIMEOUT  = MOB_EVT_TIMEOUT;
}
