package nnnmc.seanet.controller.multipath.beans;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/6/29
 * @since SeaCentralCtl 1.4.0
 **/
public class PathRtt {
    private long rtt;
    private long timeStamp ;

    public PathRtt(){};
    public PathRtt(long rtt, long timeStamp){
        this.rtt = rtt;
        this.timeStamp = timeStamp;
    }

    public long getRtt(){
        return rtt;
    }
    public long getTimeStamp(){
        return timeStamp;
    }
}
