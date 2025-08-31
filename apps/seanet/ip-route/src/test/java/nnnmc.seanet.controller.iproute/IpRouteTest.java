package nnnmc.seanet.controller.iproute;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.github.benmanes.caffeine.cache.Scheduler;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
import nnnmc.seanet.common.util.IpNetUtil;
import org.apache.commons.lang3.StringUtils;
import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onlab.util.Tools;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.pof.controller.Dpid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;

import static com.google.common.base.Preconditions.checkArgument;
import static org.onosproject.pof.controller.Dpid.uri;

/**
 * @author puhaiyang
 * @since 2023/11/23 15:42
 * IpRouteApp
 */
@RunWith(EasyMockRunner.class)
public class IpRouteTest {
    private Logger logger;

    private Interner<Object> objectInterner = Interners.newWeakInterner();

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(IpRouteTest.class);
    }

    @Test
    public void testHello() {
        System.out.println("hello");
    }

    @Test
    public void testSubnet() {
        IpPrefix ipPrefix = IpPrefix.valueOf("192.168.242.1/24");
        IpAddress ipAddress = IpAddress.valueOf("192.168.242.1");
        boolean contains = ipPrefix.contains(ipAddress);
        Assert.assertTrue("subnet contains", contains);
    }


    @Test
    public void testMac() {
        MacAddress mac1 = MacAddress.valueOf("C4:70:AB:EE:25:DA");
        MacAddress mac2 = MacAddress.valueOf("C4:70:AB:EE:25:DA");
        Assert.assertTrue("mac equ", mac1.equals(mac2));
    }


    @Test
    public void sayHello() {
        System.out.println("hello");
        Integer value = null;
        AtomicReference<Integer> value1 = new AtomicReference<>();
        Integer result = Optional.ofNullable(value).orElseGet(() -> {
            value1.set(88);
            return 66;
        });
        Assert.assertTrue("eq 66", result == 66);
        Assert.assertTrue("eq 88", value1.get() == 88);
    }

    @Test
    public void testDeviceId() {
//
//
//
//        DeviceId deviceId = DeviceId.deviceId("pof:123");
//        Assert.assertNull(deviceId);

        URI uri = URI.create("pof:1234567890123456");

        checkArgument(StringUtils.equalsAny(uri.getScheme(), "device", "pof"),
                "deviceId should start with 'device' or 'pof'");
        checkArgument(StringUtils.length(uri.getRawSchemeSpecificPart()) == 16,
                "deviceId path length must be " + 16 + ",now length=" + StringUtils.length(uri.getPath()));
    }

    @Test
    public void testDeviceId2() {
//        DeviceId deviceId = DeviceId.deviceId("pof:123");
//        Assert.assertNull(deviceId);
        long dpid = 1;
        Dpid dpidObj = new Dpid(dpid);
        DeviceId deviceId = DeviceId.deviceId(uri(dpidObj));
        Assert.assertNotNull(deviceId);
    }

    @Test
    public void testDirectConnectedInterface() {
        DeviceId deviceId = DeviceId.deviceId("pof:1234567890123456");
        //sw intf
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001::1"), IpPrefix.valueOf("2001::1/96")));
        Interface intf = new Interface("veth0", new ConnectPoint(deviceId, PortNumber.portNumber(0)),
                interfaceIpAddresses, MacAddress.NONE, VlanId.NONE);

        //gateway ip
        IpAddress ipAddress = IpAddress.valueOf("2001::2");

        Interface egressIntf = IpNetUtil.directConnectedInterface(ImmutableSet.of(intf), deviceId, ipAddress);
        logger.info("egressIntf={}",egressIntf);
    }

    @Test
    public void testSync() {
        long dpid = 1;
        Dpid dpidObj = new Dpid(dpid);
        DeviceId deviceId = DeviceId.deviceId(uri(dpidObj));
        int tableId = 34;

        logger.info("start test");

        new Thread(() -> {
            myFunc(deviceId, tableId);
        }).start();

        new Thread(() -> {
            myFunc(deviceId, tableId);
        }).start();

        Tools.delay(12000);
    }

    @Test
    public void testCaffine() {
        ScheduledExecutorService scheduledExecutorService = Executors.newSingleThreadScheduledExecutor();
        Cache<String, String> flowRuleSentCache = Caffeine.newBuilder()
                .maximumSize(10_0000)
                .scheduler(Scheduler.forScheduledExecutorService(scheduledExecutorService))
                .expireAfterWrite(Duration.ofSeconds(3))
                .evictionListener((key, value, cause) -> {
                    if (cause == RemovalCause.EXPIRED) {
                        String str = (String) key;
                        logger.error("EXPIRED.info={}", str);
                    }
                })
                .build();
        for (int i = 0; i < 100; i++) {
            flowRuleSentCache.put("k" + i, "v" + i);
//            Tools.delay(1_000);
        }
        logger.info("add success");
        Tools.delay(10_000);
    }

    private void myFunc(DeviceId deviceId, int tableId) {
        String threadStr = Thread.currentThread().toString();
        logger.info("pre run," + threadStr);

//        synchronized ((deviceId.toString() + "_" + tableId).intern()) {
        synchronized (objectInterner.intern(deviceId.toString() + "_" + tableId)) {
//        synchronized ((deviceId.toString() + "_" + tableId)) {
            logger.info("start run," + threadStr);
            Tools.delay(5000);
            logger.info("end run," + threadStr);
        }
    }


}
