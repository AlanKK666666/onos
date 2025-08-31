package nnnmc.seanet.stealth.config;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.*;
import org.onosproject.cfg.ConfigService;
import org.onosproject.net.*;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.provider.ProviderId;

import java.util.*;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;
import static org.junit.Assert.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthConfigServerImplTest {

    @Mock(type = MockType.NICE)
    ConfigService configService;

    @Mock(type = MockType.NICE)
    StealthFlowRuleService stealthFlowRuleService;


    @Mock(type = MockType.NICE)
    DeviceService deviceService;


    @Mock(type = MockType.NICE)
    InterfaceService interfaceService;


    private void initMock() {
        EasyMock.expect(configService.getConfig(EasyMock.anyString())).andAnswer(() -> {
            Object[] args = EasyMock.getCurrentArguments();
            String appName = (String) args[0];
            if (STEALTH_CONFIG_COMMON_KEY.equals(appName)){
                String jsonString = "{\n" +
                        "    \"common\": {\n" +
                        "        \"seaepGlobalNa\": {\n" +
                        "            \"240e:e9:b804:4::11:5\": \"pof:0000000000000001,pof:0000000000000002\"\n" +
                        "        },\n" +
                        "        \"seaepGlobalPort\": 10090,\n" +
                        "        \"seaepLevel1Na\": {\n" +
                        "            \"240e:e9:b804:4::11:5\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                        "            \"192.168.1.1\": \"pof:0000000000000003,pof:0000000000000004\"\n" +
                        "        },\n" +
                        "        \"seaepLevel1Port\": 10061,\n" +
                        "        \"seaepLevel2Na\": {\n" +
                        "            \"240e:e9:b804:4::11:6\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                        "            \"192.168.1.2\": \"pof:0000000000000003,pof:0000000000000004\"\n" +
                        "        },\n" +
                        "        \"seaepLevel2Port\": 10062,\n" +
                        "        \"seaepLevel3Na\": {\n" +
                        "            \"240e:e9:b804:4::11:7\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                        "            \"192.168.1.2\": \"pof:0000000000000003,pof:0000000000000004\"\n" +
                        "        },\n" +
                        "        \"seaepLevel3Port\": 10063\n" +
                        "    }\n" +
                        "}";
                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode jsonNode = null;
                try {
                    jsonNode= objectMapper.readTree(jsonString);
                }catch (Exception e){
                    System.out.println(e);
                }
                return (ObjectNode) jsonNode;
            }
            String jsonString = "{\n" +
                    "    \"stealth\": {\n" +
                    "            \"stealthIds\": [\n" +
                    "             {\n" +
                    "                \"probDenominator\": 66,\n" +
                    "                \"nextNodeNum\": 3,\n" +
                    "                \"deviceIds\": \"pof:00000000000003e6,pof:00000000000003e7,pof:00000000000003e8\",\n" +
                    "                \"stealthId\": \"59acc53a05802a08ff27bad92f830efc0aaca5cc\"\n" +
                    "            },\n" +
                    "             {\n" +
                    "                \"probDenominator\": 66,\n" +
                    "                \"nextNodeNum\": 3,\n" +
                    "                \"deviceIds\": \"pof:00000000000003ed,pof:00000000000003ea,pof:00000000000003e9\",\n" +
                    "                \"stealthId\": \"59acc53a05802a08ff27bad92f830efc0aaca5ca\"\n" +
                    "            }\n" +
                    "        ]\n" +
                    "    }\n" +
                    "}";
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = null;
            try {
                jsonNode= objectMapper.readTree(jsonString);
            }catch (Exception e){
                System.out.println(e);
            }
            return (ObjectNode) jsonNode;
        }).anyTimes();
        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(() -> {
            Set<Device> sets = new HashSet<>();
            DefaultDevice device1 = new DefaultDevice(
                    new ProviderId("seanet", "0000000000000001"),
                    DeviceId.deviceId("pof:00000000000003e6"),
                    Device.Type.SWITCH,
                    null,
                    null,
                    null,
                    null,
                    new ChassisId()
            );
            device1.setTableReady(true);
            sets.add(device1);
            DefaultDevice device2 = new DefaultDevice(
                    new ProviderId("seanet", "0000000000000001"),
                    DeviceId.deviceId("pof:00000000000003ed"),
                    Device.Type.SWITCH,
                    null,
                    null,
                    null,
                    null,
                    new ChassisId()
            );
            device2.setTableReady(true);
            sets.add(device2);
            return sets;

        }).anyTimes();

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
            Set<Interface> interfaceSet = new HashSet<>();
            List< InterfaceIpAddress > ipAddresses = new ArrayList<>();
            ipAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("240e:39a:e20:1fb1:89d4:fa48:6228:52b3"), IpPrefix.IPV6_LINK_LOCAL_PREFIX));
            interfaceSet.add(new Interface(
                    "name1", new ConnectPoint(null,null),
                    ipAddresses,
                    new MacAddress(new byte[6]),
                    VlanId.vlanId((short) 100)
            ));
            return  interfaceSet;
        }).anyTimes();
        EasyMock.verify();
        EasyMock.replay(configService,stealthFlowRuleService,deviceService,interfaceService);
    }

    @Test
    public void  test_stealthDefaultConfig() {
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                interfaceService,deviceService,null,null, null,stealthFlowRuleService,
                null,configService);
        assertEquals(stealthConfigServer.getNodeUpdateIntv().intValue(),STEALTH_NEXT_NODE_UPDATE_INTV_DEFAULT);
        assertEquals(stealthConfigServer.getSeaepTryIntv().intValue(),STEALTH_SEA_EP_INTV_DEFAULT);
        assertEquals(stealthConfigServer.getSeaepTryMax().intValue(),STEALTH_SEA_EP_TRY_MAX_DEFAULT);
        DeviceId deviceId = DeviceId.deviceId("pof:00000000000003ed");
        String seaId = stealthConfigServer.getSeaIdByDeviceId(deviceId);
        System.out.println(seaId);
        assertEquals("59acc53a05802a08ff27bad92f830efc0aaca5ca", seaId);
    }

    @Test()
    public void testGetStealthDevices(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                interfaceService,deviceService,null,null, null,stealthFlowRuleService,
                null,configService);

        System.out.println(stealthConfigServer.getStealthConfDevices("59acc53a05802a08ff27bad92f830efc0aaca5ca"));
        assertTrue(stealthConfigServer.getStealthConfDevices("59acc53a05802a08ff27bad92f830efc0aaca5ca")
                .contains(DeviceId.deviceId("pof:00000000000003ed")));
    }

    @Test()
    public void testGetStealthDevicesDefault(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                interfaceService,deviceService,null,null, null,stealthFlowRuleService,
                null,configService);
        System.out.println(stealthConfigServer.getAvailablePofDevices());
        assertTrue(stealthConfigServer.getAvailablePofDevices().contains(DeviceId.deviceId("pof:00000000000003ed")));
    }

    @Test()
    public void test_getDeviceIps(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                interfaceService,deviceService,null,null, null,stealthFlowRuleService,
                null,configService);
        DeviceId deviceId = DeviceId.deviceId("pof:00000000000003ed");
//        240e:39a:e20:1fb1:89d4:fa48:6228:52b3
        System.out.println(stealthConfigServer.getDeviceIps(deviceId));
        assertTrue(stealthConfigServer.getDeviceIps(deviceId).contains(IpAddress.valueOf("240e:39a:e20:1fb1:89d4:fa48:6228:52b3")));
    }


    @Test
    public void test_seaIds(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                interfaceService,deviceService,null,null, null,stealthFlowRuleService,
                null,configService);
        Set<String> seaIds = stealthConfigServer.getSeaIds();
        assertTrue(seaIds.contains("59acc53a05802a08ff27bad92f830efc0aaca5ca"));
        assertTrue(seaIds.contains("59acc53a05802a08ff27bad92f830efc0aaca5cc"));
    }


    @Test
    public void test_isValidIP(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                interfaceService,deviceService,null,null, null,stealthFlowRuleService,
                null,configService);
        String testIp = "fe80::cc34:84d3:f4d9:8236";
        assertTrue(stealthConfigServer.isValidIP(testIp));
        testIp = "fe80::hh";
        assertFalse(stealthConfigServer.isValidIP(testIp));
        testIp = "1.1.1.1";
        assertTrue(stealthConfigServer.isValidIP(testIp));
        testIp = "1.1.1.1.1";
        assertFalse(stealthConfigServer.isValidIP(testIp));
    }

}
