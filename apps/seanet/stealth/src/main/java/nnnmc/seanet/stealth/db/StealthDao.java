package nnnmc.seanet.stealth.db;

import org.onlab.packet.IpAddress;

import java.util.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthDao {
    public static final String KEY_IPS = "IPs";
    public static final String KEY_SEA_ID = "SEAID";
    public static final String KEY_SPLIT = ",";


    private final Set<IpAddress> ipAddress;
    private final String seaId;

    public Set<IpAddress> getIpAddressSet(){ return this.ipAddress;}
    public String getSeaId(){   return this.seaId;    }

    public static List<StealthDao> listOf(List<Map<String, Object>> mapList) {
        List<StealthDao> seaIdInfo = new ArrayList<>();
        if (!mapList.isEmpty()){
            mapList.forEach(mapItem -> {
                if (mapItem.isEmpty()){
                    return;
                }
                StealthDao stealthNodeInfo = StealthDao.valueOf(mapItem);
                if (stealthNodeInfo != null) {
                    seaIdInfo.add(stealthNodeInfo);
                }
            });
        }
        return seaIdInfo;
    }

    public static StealthDao valueOf(Map<String, Object> objectMap) {
        if (objectMap ==null){
            return null;
        }
        String ipStrings = (String) objectMap.get(KEY_IPS);
        // seaId 不能为空
        String seaId = (String) objectMap.get(KEY_SEA_ID);
        if (Objects.equals(seaId, "")){
            return null;
        }
        Set<IpAddress> ips = new HashSet<>();
        if (!Objects.equals(ipStrings, "")){
            for (String ipStr :ipStrings.split(KEY_SPLIT)){
                ips.add(IpAddress.valueOf(ipStr));
            }
        }
        return new StealthDao(seaId,ips);
    }

    public StealthDao(String seaId, Set<IpAddress> ips){
        this.ipAddress = ips;
        this.seaId = seaId;
    }


    public void removeIp(IpAddress ip){
        this.ipAddress.remove(ip);
    }


    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        List<String> ips = new ArrayList<>();
        for (IpAddress ipAddress:this.ipAddress){
            ips.add(ipAddress.toString());
        }
        map.put(KEY_IPS, String.join(KEY_SPLIT,ips));
        map.put(KEY_SEA_ID, seaId);
        return map;
    }

    @Override
    public String toString() {
        return  " IPS: "+ipAddress.toString() +
                " SEAID: " + seaId
                ;
    }

    @Override
    public int hashCode() {
        return this.toString().hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof StealthDao) {
            final StealthDao that = (StealthDao) obj;
            return  this.getClass() == that.getClass() &&
                    Objects.equals(this.ipAddress, that.ipAddress)&&
                    Objects.equals(this.seaId, that.seaId)
                    ;
        }
        return false;
    }


}
