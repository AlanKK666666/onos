package nnnmc.seanet.controller.multipath.util;
//
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//
public class TestHelper {
    public static final int DEFAULT_BANDWIDTH = 100 * 1000;
//
    private final Map<Ip6Address, DeviceId> deviceMap = new ConcurrentHashMap<>();
//
//    public String jsonString = "{\n" +
//            "    \"common\": {\n" +
//            "        \"seaepGlobalNa\": \"192.168.150.101\",\n" +
//            "        \"seaepGlobalPort\": 10090,\n" +
//            "        \"seaepLevel1Na\": \"\",\n" +
//            "        \"seaepLevel1Port\": 10061,\n" +
//            "        \"seaepLevel2Na\": \"2002::3\",\n" +
//            "        \"seaepLevel2Port\": 10062,\n" +
//            "        \"seaepLevel3Na\": \"\",\n" +
//            "        \"seaepLevel3Port\": 10063\n" +
//            "    },\n" +
//            "    \"multipath\": {\n" +
//            "        \"weight\": [\n" +
//            "          {\n" +
//            "            \"deviceId\": \"pof:00000000000003e9\",\n" +
//            "            \"topoWeight\": \"7,8,1,1,1,1,1,1,4,5,6,0,0,0,0,4\"\n" +
//            "          },\n" +
//            "          {\n" +
//            "            \"deviceId\": \"pof:00000000000003ea\",\n" +
//            "            \"topoWeight\": \"7,8,1,1,1,1,1,1,4,5,7,0,0,0,0,4\"\n" +
//            "          }\n" +
//            "       ]\n" +
//            "    }\n" +
//            "}";
//
    public void addDevice(Ip6Address ip6Address, DeviceId deviceId) {
        deviceMap.put(ip6Address, deviceId);
    }
//
    public List<Device> getDevices() {
        List<Device> devices = new ArrayList<>();
        deviceMap.values().forEach(deviceId -> {
            devices.add(getDevice(deviceId));
        });
        return devices;
    }
//
    public Device getDevice(DeviceId deviceId) {
        try {
            Constructor<DefaultDevice> constructor = DefaultDevice.class.getDeclaredConstructor();
            constructor.setAccessible(true);

            DefaultDevice defaultDevice = constructor.newInstance();

            BeanUtil.setValue(defaultDevice, "id", deviceId);
            BeanUtil.setValue(defaultDevice, "upBandwidth", DEFAULT_BANDWIDTH);
            BeanUtil.setValue(defaultDevice, "downBandwidth", DEFAULT_BANDWIDTH);
            BeanUtil.setValue(defaultDevice, "isTableReady",true);
            BeanUtil.setValue(defaultDevice, "nodeType", Device.NodeType.BIG_NODE);

            return defaultDevice;
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }
//
}
