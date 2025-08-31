package nnnmc.seanet.stealth.config;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/

public class StealthConfigObject{
    private final Set<DeviceId> deviceIds;
    private final Set<IpAddress> ips;
    private final String seaId;
    private  int probNumerator;
    private  int probDenominator;
    private  int nextNodeNum;


    public StealthConfigObject(String seaId, int probNumerator, int probDenominator, int nextNodeNum){
        this.deviceIds = ConcurrentHashMap.newKeySet();
        this.ips = ConcurrentHashMap.newKeySet();
        this.seaId = seaId;
        this.probNumerator = probNumerator;
        this.probDenominator = probDenominator;
        this.nextNodeNum = nextNodeNum;
    }

    public void setDeviceIds(Set<DeviceId> deviceIds){
        this.deviceIds.clear();
        if (deviceIds != null){
            this.deviceIds.addAll(deviceIds);
        }
    }

    public void setDeviceIps(Set<IpAddress> ips){
        this.ips.clear();
        if (ips != null){
            this.ips.addAll(ips);
        }
    }

    public String getSeaId() {
        return seaId;
    }

    public Set<DeviceId> getDeviceIds() {
        return new HashSet<>(this.deviceIds);
    }

    public Set<IpAddress> getIps() {
        return new HashSet<>(ips);
    }

    public void setProbDenominator(int probDenominator) {
        this.probDenominator = probDenominator;
    }

    public int getProbDenominator() {
        return this.probDenominator;
    }

    public void setProbNumerator(int probNumerator) {
        this.probNumerator = probNumerator;
    }

    public int getProbNumerator() {
        return this.probNumerator;
    }

    public void setNextNodeNum(int nextNodeNum) {
        this.nextNodeNum = nextNodeNum;
    }

    public int getNextNodeNum() {
        return this.nextNodeNum;
    }

    public boolean equalTo(StealthConfigObject other){
        if (!Objects.equals(this.seaId, other.seaId)){
            return false;
        }
        if (!this.deviceIds.equals(other.deviceIds)){
            return false;
        }
        if (!Objects.equals(this.probDenominator, other.probDenominator) ||
                !Objects.equals(this.probNumerator, other.probNumerator) ||
                !Objects.equals(this.nextNodeNum, other.nextNodeNum)
        ){
            return false;
        }
        return true;
    }

    public boolean isUpdateProb(StealthConfigObject other){
        if (!Objects.equals(this.probDenominator, other.probDenominator) ||
                !Objects.equals(this.probNumerator, other.probNumerator) ||
                !Objects.equals(this.nextNodeNum, other.nextNodeNum)
        ){
            return true;
        }
        return false;
    }

    public boolean isUpdateNextNodeNum(StealthConfigObject other){
        if (!Objects.equals(this.nextNodeNum, other.nextNodeNum)){
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return "StealthConfigObject{" +
                "deviceIds=" + deviceIds +
                ", seaId='" + seaId + '\'' +
                ", probNumerator=" + probNumerator +
                ", probDenominator=" + probDenominator +
                ", nextNodeNum=" + nextNodeNum +
                '}';
    }
}

