package nnnmc.seanet.multicast.dao.impl;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastTable;
import nnnmc.seanet.multicast.dao.MulticastDao;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.tool.MongoDBUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class MulticastDaoTest {

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;

    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;

    @Mock(type = MockType.NICE)
    private PacketService packetService;

    @Mock(type = MockType.NICE)
    private IDatabase database;

    @Mock(type = MockType.NICE)
    private SeaepService seaepService;

    @Mock(type = MockType.NICE)
    private static TaskExecuteService taskExecuteService;

    @Mock(type = MockType.NICE)
    private ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    PortStatisticsService portStatisticsService;


    //"mongodb://onos:RockAndRoll666!@127.0.0.1:30001,127.0.0.1:30002,127.0.0.1:30003/?replicaSet=seanetReplset";
    public static final String uri = "mongodb://admin:123456@192.168.140.211:27017/?replicaSet=MongoSet";

    private static MulticastService multicastService;
    protected static MulticastDao multicastDao;
    protected static IDatabase iDatabase;
    protected static MongoClient mongoClient;


    @BeforeClass
    public static void init() {
        Pair<MongoClient, IDatabase> clientAndDataBase = MongoDBUtil.initVirtualDataBase();
        iDatabase = clientAndDataBase.getRight();
        mongoClient = clientAndDataBase.getLeft();

        // MulticastDaoImpl.init(iDatabase, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();

        multicastService = MulticastServiceImpl.getInstance();
    }

    @AfterClass
    public static void finalized() {
        clearOperations();
        clearSeaIdInfos();

        if (Objects.nonNull(mongoClient)) {
            MongoDatabase mongoDatabase = mongoClient.getDatabase(MongoDBUtil.DB_NAME_ONOS);
            mongoDatabase.drop();
            mongoClient.close();
        }
        MongoDBUtil.clearVirtualDataBase();
    }

    @Before
    public void beforeEach() {
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);

        clearOperations();
        clearSeaIdInfos();
        clearMulticastTable();
    }

    private static void clearSeaIdInfos() {
        MulticastCacheDaoImpl MulticastCacheDaoImpl = getMulticastCacheDaoImpl();
        Map deviceSeaIdInfoMap = BeanTools.getValue(MulticastCacheDaoImpl, "deviceSeaIdInfoMap", Map.class);
        if (deviceSeaIdInfoMap != null) {
            deviceSeaIdInfoMap.clear();
        }
    }

    private static void clearOperations() {
        try {
            ConcurrentLinkedQueue writeModels = BeanTools.getValue(multicastDao, "writeModels", ConcurrentLinkedQueue.class);
            if (writeModels != null) {
                writeModels.clear();
            }
            AtomicInteger writeModelSize = BeanTools.getValue(multicastDao, "writeModelSize", AtomicInteger.class);
            if (writeModelSize != null) {
                writeModelSize.set(0);
            }
        } catch (Exception ignored) {
        }
    }

    private static void clearMulticastTable() {
        iDatabase.delete(MulticastTable.MULTICAST_SEAID_INFO, new HashMap<>());
    }

    private static MulticastCacheDaoImpl getMulticastCacheDaoImpl() {
        return BeanTools.getValue(multicastDao, "MulticastCacheDaoImpl", MulticastCacheDaoImpl.class);
    }

    public List<MulticastSeaIdInfo> querySeaIdInfosFromDb() {
        return (List<MulticastSeaIdInfo>) BeanTools.invokeMethod(multicastDao, "queryAllSeaIdInfoByDb");
    }

    public MulticastSeaIdInfo querySeaIdInfoFromDb(DeviceId deviceId, SeaId seaId) {
        List<MulticastSeaIdInfo> seaIdInfos = querySeaIdInfosFromDb();
        if (CollectionUtils.isEmpty(seaIdInfos)) {
            return null;
        }
        return seaIdInfos.stream().filter(seaIdInfo -> {
            return (Objects.isNull(deviceId) || Objects.equals(seaIdInfo.getDeviceId(), deviceId))
                    && (Objects.isNull(seaId) || Objects.equals(seaIdInfo.getSeaId(), seaId));
        }).findFirst().orElse(null);
    }

    @Test
    public void test_load_all_seaIdInfoFromDb() {
        multicastDao.loadAllSeaIdInfoFromDb();
        MulticastCacheDaoImpl MulticastCacheDaoImpl = getMulticastCacheDaoImpl();
        Collection<MulticastSeaIdInfo> seaIdInfos = MulticastCacheDaoImpl.queryAllSeaIdInfo();
        assertEquals(0, seaIdInfos.size());
    }


    @Test
    public void test_add_seaIdInfo() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000003");
        SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(deviceId, seaId);
        seaIdInfo.setSourcePeIp(Ip6Address.valueOf("2408:1234:5678::1234"));
        multicastDao.addSeaIdInfo(seaIdInfo);

        MulticastSeaIdInfo seaIdInfoInDb = multicastDao.querySeaIdInfo(deviceId, seaId);
        // MulticastSeaIdInfo seaIdInfoInDb = querySeaIdInfoFromDb(deviceId, seaId);
        assertNotNull(seaIdInfoInDb);
    }
}