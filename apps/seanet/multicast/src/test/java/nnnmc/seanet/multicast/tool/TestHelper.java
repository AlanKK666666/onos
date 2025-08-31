package nnnmc.seanet.multicast.tool;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.BandwidthStats;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.DeviceSeaId;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.dao.impl.MulticastLittleNodeDaoImpl;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.IdpHeader;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.seaep.SeaepMsgCtx;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.task.MulticastCtlTask;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.Province;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import com.github.benmanes.caffeine.cache.Cache;
import org.onosproject.net.packet.DefaultInboundPacket;
import org.onosproject.net.packet.DefaultPacketContext;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;

import static org.junit.Assert.*;

public class TestHelper {
    private final Map<Ip6Address, DeviceId> littleNodeDeviceMap = new ConcurrentHashMap<>();
    private AtomicBoolean findLittleNode = new AtomicBoolean(true);
    private final Map<Ip6Address, DeviceId> edgeDeviceMap = new ConcurrentHashMap<>();
    private final Map<Ip6Address, DeviceId> sourceDeviceMap = new ConcurrentHashMap<>();
    private final Map<SeaId, List<Ip6Address>> seaIdIpMap = new ConcurrentHashMap<>();

    private final Map<Ip6Address, Device.ISPType> ispMap = new ConcurrentHashMap<>();
    private final Map<DeviceId, Device.ISPType> littleNodeIspMap = new ConcurrentHashMap<>();

    private final Device.ISPType defaultIsp = Device.ISPType.CHINA_TELECOM;
    public static final int DEFAULT_BANDWIDTH = 100 * 1000;

    public TestHelper() {
        clearConsumer();
    }

    public void addLittleNode(Ip6Address ip6Address, DeviceId deviceId) {
        addDeviceMap(littleNodeDeviceMap, ip6Address, defaultIsp, deviceId);
        setLittleNodeIsp(deviceId, defaultIsp);
    }

    public void addLittleNode(Ip6Address ip6Address, DeviceId deviceId, Device.ISPType ispType) {
        addDeviceMap(littleNodeDeviceMap, ip6Address, ispType, deviceId);
        setLittleNodeIsp(deviceId, ispType);
    }

    public void removeLittleNode(Ip6Address ip6Address, DeviceId deviceId) {
        removeDeviceMap(littleNodeDeviceMap, ip6Address, defaultIsp, deviceId);
    }

    public void setLittleNodeIsp(DeviceId deviceId, Device.ISPType ispType) {
        littleNodeIspMap.put(deviceId, ispType);
    }

    public Device.ISPType getLittleNodeIsp(DeviceId deviceId) {
        return littleNodeIspMap.get(deviceId);
    }

    public void addEdgeNode(Ip6Address ip6Address, DeviceId deviceId) {
        addDeviceMap(edgeDeviceMap, ip6Address, defaultIsp, deviceId);
    }

    public void addEdgeNode(Ip6Address ip6Address, DeviceId deviceId, Device.ISPType ispType) {
        addDeviceMap(edgeDeviceMap, ip6Address, ispType, deviceId);
    }

    public void removeEdgeNode(Ip6Address ip6Address, DeviceId deviceId) {
        removeDeviceMap(edgeDeviceMap, ip6Address, defaultIsp, deviceId);
    }

    public void addEdgeNode(Ip6Address ip6Address, Device.ISPType ispType, DeviceId deviceId) {
        addDeviceMap(edgeDeviceMap, ip6Address, ispType, deviceId);
        ispMap.put(ip6Address, ispType);
    }

    public void addSourceNode(Ip6Address ip6Address, DeviceId deviceId) {
        addDeviceMap(sourceDeviceMap, ip6Address, defaultIsp, deviceId);
    }

    public void addSourceNode(Ip6Address ip6Address, Device.ISPType ispType, DeviceId deviceId) {
        addDeviceMap(sourceDeviceMap, ip6Address, ispType, deviceId);
    }

    public void removeSourceNode(Ip6Address ip6Address, DeviceId deviceId) {
        removeDeviceMap(sourceDeviceMap, ip6Address, defaultIsp, deviceId);
    }

    private void addDeviceMap(Map<Ip6Address, DeviceId> deviceMap, Ip6Address ip6Address, Device.ISPType ispType, DeviceId deviceId) {
        deviceMap.put(ip6Address, deviceId);
        ispMap.put(ip6Address, ispType);
    }

    private void removeDeviceMap(Map<Ip6Address, DeviceId> deviceMap, Ip6Address ip6Address, Device.ISPType ispType, DeviceId deviceId) {
        deviceMap.remove(ip6Address, deviceId);
        ispMap.remove(ip6Address, ispType);
    }

    public void addSeaIdIp(SeaId seaId, Ip6Address ip6Address) {
        seaIdIpMap.compute(seaId, (seaid, ips) -> {
            if (CollectionUtils.isEmpty(ips)) {
                List<Ip6Address> ipList = new CopyOnWriteArrayList<>();
                ipList.add(ip6Address);
                return ipList;
            } else {
                ips.add(ip6Address);
                return ips;
            }
        });
    }

    public void clearSeaIdIp(SeaId seaId) {
        seaIdIpMap.computeIfPresent(seaId, (seaid, ips) -> {
            if (CollectionUtils.isNotEmpty(ips)) {
                ips.clear();
            }
            return ips;
        });
        if (Objects.equals(AppConfig.getLittleProviderSeaId(), seaId)) {
            findLittleNode.set(false);
        }
    }

    public void disableLittleNode() {
        findLittleNode.set(false);
    }

    public void enableLittleNode() {
        findLittleNode.set(true);
    }

    public List<Ip6Address> getAllIps(SeaId seaId) {
        if (Objects.equals(AppConfig.getLittleProviderSeaId(), seaId)) {
            if (findLittleNode.get()) {
                return getLittleNodeIps();
            }
            return Collections.emptyList();
        }
        return seaIdIpMap.get(seaId);
    }

    public List<Ip6Address> getLittleNodeIps() {
        return new ArrayList<>(littleNodeDeviceMap.keySet());
    }

    public Set<Interface> getInterfaces(Object ipOrDeviceId) {
        Map<Ip6Address, DeviceId> deviceIdMap = new HashMap<>(littleNodeDeviceMap);
        deviceIdMap.putAll(edgeDeviceMap);
        deviceIdMap.putAll(sourceDeviceMap);

        Ip6Address ip = null;
        DeviceId deviceId = null;
        if (ipOrDeviceId instanceof Ip6Address) {
            ip = ((Ip6Address) ipOrDeviceId);
            deviceId = deviceIdMap.get(ip);
        } else {
            deviceId = ((DeviceId) ipOrDeviceId);
            DeviceId finalDeviceId = deviceId;
            ip = deviceIdMap.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(finalDeviceId))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(Ip6Address.ZERO);
        }
        DeviceId findDeviceId = deviceId;
        AtomicInteger portNum = new AtomicInteger(0);
        return deviceIdMap.entrySet().stream()
                .filter(entry -> Objects.equals(entry.getValue(), findDeviceId))
                .map(Map.Entry::getKey)
                .map(ipv6 -> {
                    InterfaceIpAddress interfaceIpAddress = new InterfaceIpAddress(ipv6, IpPrefix.valueOf(ipv6, 96));
                    Interface intf = new Interface(portNum.toString(), new ConnectPoint(findDeviceId, PortNumber.portNumber(portNum.getAndIncrement())),
                            Collections.singletonList(interfaceIpAddress), MacAddress.ZERO, VlanId.NONE);
                    Device.ISPType ispType = getIspType(ipv6);
                    int ispValue = Objects.isNull(ispType) ? Device.ISPType.CHINA_TELECOM.ordinal() : ispType.ordinal();
                    BeanTools.setValue(intf, "ispType", ispValue);
                    return intf;
                })
                .collect(Collectors.toSet());
    }

    public DeviceId getDevice(Ip6Address dstIp) {
        if (littleNodeDeviceMap.containsKey(dstIp)) {
            return littleNodeDeviceMap.get(dstIp);
        }
        if (edgeDeviceMap.containsKey(dstIp)) {
            return edgeDeviceMap.get(dstIp);
        }
        if (sourceDeviceMap.containsKey(dstIp)) {
            return sourceDeviceMap.get(dstIp);
        }
        return DeviceId.NONE;
    }

    public boolean isDeviceAvailable(DeviceId deviceId) {
        if (littleNodeDeviceMap.containsValue(deviceId)) {
            return true;
        }
        if (edgeDeviceMap.containsValue(deviceId)) {
            return true;
        }
        if (sourceDeviceMap.containsValue(deviceId)) {
            return true;
        }
        return false;
    }

    public Device getDevice(DeviceId deviceId, Province province) {

        try {
            Constructor<DefaultDevice> constructor = DefaultDevice.class.getDeclaredConstructor();
            constructor.setAccessible(true);

            DefaultDevice defaultDevice = constructor.newInstance();

            BeanTools.setValue(defaultDevice, "id", deviceId);

            BeanTools.setValue(defaultDevice, "upBandwidth", DEFAULT_BANDWIDTH);
            BeanTools.setValue(defaultDevice, "downBandwidth", DEFAULT_BANDWIDTH);
            BeanTools.setValue(defaultDevice, "isTableReady", true);

            Device.NodeType nodeType = getNodeType(deviceId);
            BeanTools.setValue(defaultDevice, "nodeType", nodeType);

            if (nodeType.equals(Device.NodeType.LITTLE_NODE)) {
                try {
                    BeanTools.setValue(defaultDevice, "ispType", getLittleNodeIsp(deviceId));
                } catch (Exception e) {
                }
            }

            try {
                BeanTools.setValue(defaultDevice, "province", province);
            } catch (Exception e) {
            }

            return defaultDevice;
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                 InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    public Device getDevice(DeviceId deviceId) {
        Province province = Province.UNKNOWN;
        if (isLittleNode(deviceId)) {
            DeviceNodeInfo nodeInfo = getNodeInfo(deviceId);
            if (Objects.nonNull(nodeInfo)) {
                province = nodeInfo.getProvince();
            }
        }
        return getDevice(deviceId, province);
    }

    public List<Device> getDevices() {
        List<Device> devices = new ArrayList<>();

        littleNodeDeviceMap.values().forEach(deviceId -> {
            devices.add(getDevice(deviceId));
        });

        edgeDeviceMap.values().forEach(deviceId -> {
            devices.add(getDevice(deviceId));
        });

        sourceDeviceMap.values().forEach(deviceId -> {
            devices.add(getDevice(deviceId));
        });
        System.out.println("getDevices:" + devices);
        return devices;
    }

    public Device.ISPType getIspType(Ip6Address ip6Address) {
        boolean littleNode = isLittleNode(ip6Address);
        if (littleNode) {
            DeviceId deviceId = getDevice(ip6Address);
            return littleNodeIspMap.get(deviceId);
        }
        return ispMap.get(ip6Address);
    }

    private Device.NodeType getNodeType(DeviceId deviceId) {
        if (isLittleNode(deviceId)) {
            return Device.NodeType.LITTLE_NODE;
        }
        return Device.NodeType.BIG_NODE;
    }

    public boolean isLittleNode(DeviceId deviceId) {
        return littleNodeDeviceMap.containsValue(deviceId);
    }

    private boolean isLittleNode(Ip6Address ip6Address) {
        return littleNodeDeviceMap.containsKey(ip6Address);
    }

    public void initDeviceLoad(DeviceId deviceId, AppConfig.LoadLevel loadLevel) {
        BandwidthStats bandwidthStats = getBandwidthStats(loadLevel);
        System.out.println(deviceId + " getUsedUpBandwidth() = " + bandwidthStats.getUsedUpBandwidth());
        Ip6Address ip = getIp(deviceId);

        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder()
                .deviceId(deviceId)
                .ip6Address(ip)
                .ispType(getIspType(ip))
                .upBandwidthLoadRate(bandwidthStats.getUpBandwidthLoadRate())
                .downBandwidthLoadRate(bandwidthStats.getDownBandwidthLoadRate())
                .build();
        MulticastLittleNodeDaoImpl multicastLittleNodeDao = MulticastLittleNodeDaoImpl.getInstance();
        multicastLittleNodeDao.addNodeInfo(deviceId, nodeInfo);
    }

    public void initDeviceInfo(DeviceNodeInfo deviceNodeInfo) {
        if (Objects.isNull(deviceNodeInfo.getDeviceId())) {
            deviceNodeInfo.setDeviceId(getDevice(deviceNodeInfo.getIp6Address()));
        }
        MulticastLittleNodeDaoImpl multicastLittleNodeDao = MulticastLittleNodeDaoImpl.getInstance();
        multicastLittleNodeDao.addNodeInfo(deviceNodeInfo.getDeviceId(), deviceNodeInfo);
    }

    private Ip6Address getIp(DeviceId deviceId) {
        return littleNodeDeviceMap.entrySet().stream()
                .filter(entry -> Objects.equals(entry.getValue(), deviceId))
                .findFirst()
                .map(Map.Entry::getKey)
                .orElse(Ip6Address.ZERO);

    }

    public void clearDeviceNodeLoad(DeviceId deviceId) {
        Cache<Ip6Address, DeviceNodeInfo> ipInfoMap = getIpNodeInfoMap();
        Ip6Address ip = getIp(deviceId);
        ipInfoMap.invalidateAll();

        Cache<DeviceId, DeviceNodeInfo> deviceIdInfoMap = getDeviceIdInfoMap();
        deviceIdInfoMap.invalidateAll();
    }

    public void clearDeviceNodeLoad() {
        clearDeviceNodeLoad(null);
    }

    public static DeviceNodeInfo getNodeInfo(DeviceId deviceId) {
        return getDeviceIdInfoMap().getIfPresent(deviceId);
    }

    public static Cache<DeviceId, DeviceNodeInfo> getDeviceIdInfoMap() {
        return (Cache<DeviceId, DeviceNodeInfo>) getNodeInfoCache("deviceIdInfoMap");
    }

    public static Cache<Ip6Address, DeviceNodeInfo> getIpNodeInfoMap() {
        return (Cache<Ip6Address, DeviceNodeInfo>) getNodeInfoCache("ipInfoMap");
    }

    public void initDeviceLoad(AppConfig.LoadLevel loadLevel) {
        System.out.println("init all device load " + new Date());
        Cache<Ip6Address, DeviceNodeInfo> ipInfoMap = getIpNodeInfoMap();
        Cache<DeviceId, DeviceNodeInfo> deviceIdInfoMap = getDeviceIdInfoMap();

        ipInfoMap.invalidateAll();
        deviceIdInfoMap.invalidateAll();

        try {
            Thread.sleep(2);
        } catch (InterruptedException e) {
        }
        littleNodeDeviceMap.values().forEach(littleNodeDevice -> {
            initDeviceLoad(littleNodeDevice, loadLevel);
        });
    }

    private static Cache<?, DeviceNodeInfo> getNodeInfoCache(String filedName) {
        return BeanTools.getValue(MulticastLittleNodeDaoImpl.getInstance(), filedName, Cache.class);
    }

    public static BandwidthStats getBandwidthStats(AppConfig.LoadLevel loadLevel) {
        Float directMaxLoad = BeanTools.getValue(AppConfig.class, "directMaxLoad", Float.class);
        Float indirectMaxLoad = BeanTools.getValue(AppConfig.class, "indirectMaxLoad", Float.class);
        float loadRate = 0f;
        if (Objects.equals(AppConfig.LoadLevel.INDIRECT, loadLevel)) {
            loadRate = directMaxLoad.floatValue() + 0.1f;
        } else if (Objects.equals(AppConfig.LoadLevel.REJECT, loadLevel)) {
            loadRate = indirectMaxLoad.floatValue() + 0.1f;
        }
        BandwidthStats bandwidthStats = new BandwidthStats(loadRate, loadRate);

        if (Objects.equals(AppConfig.LoadLevel.DIRECT, loadLevel)) {
            return bandwidthStats;
        }
        BeanTools.setValue(bandwidthStats, "usedUpBandwidth", (int) (DEFAULT_BANDWIDTH * loadRate));
        BeanTools.setValue(bandwidthStats, "upBandwidthLoadRate", loadRate);
        BeanTools.setValue(bandwidthStats, "downBandwidthLoadRate", loadRate);
        return bandwidthStats;
    }

    public void initSeaIdInfo(MulticastSeaIdInfo seaIdInfo) {
        Field cacheField = BeanTools.getField(MulticastCacheDaoImpl.class, "deviceSeaIdInfoMap");
        Map<DeviceSeaId, MulticastSeaIdInfo> deviceSeaIdInfoMap = new ConcurrentHashMap<>();
        if (Objects.nonNull(seaIdInfo)) {
            deviceSeaIdInfoMap.put(DeviceSeaId.valueOf(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId()), seaIdInfo);
        }
        try {
            cacheField.set(MulticastCacheDaoImpl.getInstance(), deviceSeaIdInfoMap);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public void addSeaIdInfo(MulticastSeaIdInfo seaIdInfo) {
        Map<DeviceSeaId, MulticastSeaIdInfo> deviceSeaIdInfoMap = BeanTools.getValue(MulticastCacheDaoImpl.getInstance(), "deviceSeaIdInfoMap", Map.class);
        if (Objects.nonNull(seaIdInfo)) {
            deviceSeaIdInfoMap.put(DeviceSeaId.valueOf(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId()), seaIdInfo);
        }
    }

    public static void clearConsumer() {
        Map<TaskKey, MulticastCtlTaskEle> ctlMsgTaskMap = BeanTools.getValue(MulticastServiceImpl.getInstance(),
                "ctlMsgTaskMap", Map.class);
        BeanTools.setValue(MulticastServiceImpl.getInstance(), "ctlMsgTaskMap", new ConcurrentHashMap<>());
    }

    public static void assertConsumer(MulticastSeaIdInfo seaIdInfo, MulticastCtlMsgType sendMsgType, MulticastNode sendTo, int size, int seqNum) {
        TaskKey taskKey = TaskKey.valueOf(sendMsgType.getMsgFlag(), seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), sendTo, seqNum);
        assertConsumer(taskKey, size);
    }

    public static void assertConsumer(TaskKey taskKey, int expectConsumerNum) {
        try {
            Map<TaskKey, MulticastCtlTaskEle> ctlMsgTaskMap = BeanTools.getValue(MulticastServiceImpl.getInstance(),
                    "ctlMsgTaskMap", Map.class);
            MulticastCtlTaskEle taskEle = ctlMsgTaskMap.get(taskKey);
            if (expectConsumerNum <= 0) {
                assertNull(taskEle);
                return;
            }
            assertNotNull(taskEle);
            ConcurrentLinkedQueue<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> consumers =
                    BeanTools.getValue(taskEle, "consumerQueue", ConcurrentLinkedQueue.class);
            System.out.println("consumers = " + consumers);
            assertEquals(expectConsumerNum, consumers.size());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void consumerTask(TaskKey taskKey) {
        try {
            Map<TaskKey, MulticastCtlTaskEle> ctlMsgTaskMap = BeanTools.getValue(MulticastServiceImpl.getInstance(),
                    "ctlMsgTaskMap", Map.class);
            MulticastCtlTaskEle taskEle = ctlMsgTaskMap.get(taskKey);

            assertNotNull(taskEle);
            taskEle.consume(MulticastServiceImpl.getInstance());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void consumerTask() {
        try {
            MulticastCtlTask task = BeanTools.getValue(MulticastServiceImpl.getInstance(),
                    "ctlTask", MulticastCtlTask.class);

            assertNotNull(task);
            task.run();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void checkGraft(MulticastCtlMsg msg,boolean... isEdge){
        System.out.println("TestMsg checkGraft");
        assertFalse(msg.getMsgType().equals(MulticastCtlMsgType.GRAFT_INDIRECT));
        Set<CustomInfoType> graftCustominfos = new HashSet<>(Set.of(CustomInfoType.GRAFT_FLAG));
        //check graft ok's tree level
        if(msg.getMsgType().getCustomInfoFlag() == MulticastCtlMsgType.GRAFT_OK.getCustomInfoFlag()) {
            //graftCustominfos.add(CustomInfoType.TREE_LEVEL);
        }
        //remove edgepe graft failed's source ip
        if(msg.getMsgType().getCustomInfoFlag() == MulticastCtlMsgType.GRAFT_FAILED.getCustomInfoFlag()) {
            graftCustominfos.remove(CustomInfoType.JOIN_SRC_IP);
        }
        if(AppConfig.getCheckSeqNum()){
            graftCustominfos.add(CustomInfoType.SEQ);
        }
        if(isEdge.length>0){
            boolean[] isEdgeArray = isEdge.clone();
            if(isEdgeArray[0]){
                graftCustominfos.remove(CustomInfoType.SEQ);
            }
        }
        graftCustominfos.forEach(custominfo -> {
            assertTrue(msg.getCustomInfo(custominfo).isPresent());
            System.out.println("TestMsg checkGraft,type:"+custominfo.getType()+",value:"+msg.getCustomInfo(custominfo).toString());

            Optional<Integer> num = msg.getCustomInfos().stream().map(customInfo -> {
                if (customInfo.getType().equals(custominfo)) {
                    return 1;
                }
                return 0;
            }).reduce(Integer::sum);
            assertEquals((Integer) 1 , num.orElse(0));
            if(custominfo.equals(CustomInfoType.SEQ)){
                Optional<CustomInfo> seqNumOpt = msg.getCustomInfo(CustomInfoType.SEQ);
                int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
                assertEquals(seqNum, MsgUtil.getLastSeq());
            }
        });
    }

    public static void checkJoin(MulticastCtlMsg msg) {
        System.out.println("TestMsg checkJoin");
        Set<CustomInfoType> joinCustominfos = new HashSet<>(Set.of(CustomInfoType.CLUSTER_FLAG,
                CustomInfoType.URL,CustomInfoType.DIRECT_FLAG,CustomInfoType.ISP));
        if(msg.getMsgType().equals(MulticastCtlMsgType.REQUEST)){
            joinCustominfos = new HashSet<>(Set.of(CustomInfoType.URL,CustomInfoType.ISP));
        }
        if(AppConfig.getCheckSeqNum()){
            joinCustominfos.add(CustomInfoType.SEQ);
        }
        joinCustominfos.forEach(joinCustominfo -> {
            assertTrue(msg.getCustomInfo(joinCustominfo).isPresent());
            Optional<Integer> num = msg.getCustomInfos().stream().map(customInfo -> {
                if (customInfo.getType().equals(joinCustominfo)) {
                    System.out.println("TestMsg checkJoin,type:"+joinCustominfo.getType()+",value:"+customInfo.toString());
                    return 1;
                }
                return 0;
            }).reduce(Integer::sum);
            assertEquals((Integer) 1, num.orElse(0));
            if(joinCustominfo.equals(CustomInfoType.SEQ)){
                Optional<CustomInfo> seqNumOpt = msg.getCustomInfo(CustomInfoType.SEQ);
                int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
                assertEquals(seqNum, MsgUtil.getLastSeq());
            }
        });
    }

    public static void checkSEQ(MulticastCtlMsg msg) {
        System.out.println("TestMsg checkSEQ");
        Set<CustomInfoType> custominfos = new HashSet<>(Set.of(CustomInfoType.SEQ));
        if(!AppConfig.getCheckSeqNum()){
            return;
        }
        custominfos.forEach(custominfo -> {
            assertTrue(msg.getCustomInfo(custominfo).isPresent());

            Optional<Integer> num = msg.getCustomInfos().stream().map(customInfo -> {
                if (customInfo.getType().equals(custominfo)) {
                    return 1;
                }
                return 0;
            }).reduce(Integer::sum);
            assertEquals((Integer) 1, num.orElse(0));
            Optional<CustomInfo> seqNumOpt = msg.getCustomInfo(CustomInfoType.SEQ);
            int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
            assertEquals(seqNum, MsgUtil.getLastSeq());
        });
    }
    public static void checkUpdate(MulticastCtlMsg msg) {
        System.out.println("TestMsg checkUpdate");
        Set<CustomInfoType> custominfos = new HashSet<>(Set.of(CustomInfoType.UPDATE_INFO));
        if(AppConfig.getCheckSeqNum()){
            custominfos.add(CustomInfoType.SEQ);
        }
        custominfos.forEach(custominfo -> {
            assertTrue(msg.getCustomInfo(custominfo).isPresent());
            Optional<Integer> num = msg.getCustomInfos().stream().map(customInfo -> {
                if (customInfo.getType().equals(custominfo)) {
                    return 1;
                }
                return 0;
            }).reduce(Integer::sum);
            assertEquals((Integer) 1, num.orElse(0));
            if(custominfo.equals(CustomInfoType.SEQ)){
                Optional<CustomInfo> seqNumOpt = msg.getCustomInfo(CustomInfoType.SEQ);
                int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
                assertEquals(seqNum, MsgUtil.getLastSeq());
            }
        });
    }

    public static void checkBandwidthQuery(MulticastCtlMsg msg) {
        System.out.println("TestMsg checkBandwidthQuery");
        Set<CustomInfoType> custominfos = new HashSet<>(Set.of(CustomInfoType.BANDWIDTH));
        custominfos.forEach(custominfo -> {
            assertTrue(msg.getCustomInfo(custominfo).isPresent());
            Optional<Integer> num = msg.getCustomInfos().stream().map(customInfo -> {
                if (customInfo.getType().equals(custominfo)) {
                    return 1;
                }
                return 0;
            }).reduce(Integer::sum);
            assertEquals((Integer) 1, num.orElse(0));
        });
    }

    public static void clearSEAEPMsg(SeaepService seaepService) {
        Cache<Integer, SeaepMsgCtx> seaepMsgCache = (Cache<Integer, SeaepMsgCtx>) BeanTools.getValue(seaepService,
                "seaepMsgCache", Cache.class);
        seaepMsgCache.invalidateAll();
    }

    public static PacketContext createInboundPacket(DeviceId deviceId, Ip6Address dstIp, MulticastCtlMsg msg) {
        Ethernet eth = new Ethernet();
        eth.setDestinationMACAddress(MacAddress.ZERO);
        eth.setSourceMACAddress(MacAddress.ZERO);
        eth.setEtherType(Ethernet.TYPE_IPV6);

        IPv6 ipv6 = new IPv6();
        ipv6.setSourceAddress(Ip6Address.ZERO.toOctets());
        ipv6.setDestinationAddress(dstIp.toOctets());
        ipv6.setHopLimit((byte) 255);
        ipv6.setNextHeader((byte) IdpHeader.IPV6_NEXT_HEADER_IDP);

        byte[] msgBytes = msg.serialize();

        ipv6.setPayload(new Data(msgBytes));
        eth.setPayload(ipv6);

        ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        InboundPacket inPacket = new DefaultInboundPacket(
                new ConnectPoint(deviceId, PortNumber.portNumber(AppConfig.getCltManagerPort())),
                eth,
                byteBuffer,
                null,
                // 网关从45表PKTIN
                Optional.of(IndexTableId.of(MulticastFlowService.OFIB_STEP1_TABLE_ID)),
                null);

        PacketContext context = new PktInPacketContext(127L, inPacket, null, false);
        return context;
    }

    public static class PktInPacketContext extends DefaultPacketContext {
        public PktInPacketContext(long time, InboundPacket inPkt, OutboundPacket outPkt, boolean block) {
            super(time, inPkt, outPkt, block);
        }

        @Override
        public void send() {
        }
    }
}
