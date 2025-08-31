package nnnmc.seanet.idp.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.device.DeviceService;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import static nnnmc.seanet.idp.consts.PropertyConst.*;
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
public class IdpConfigServiceImplTest {

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    NodeId local;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    MastershipService mastershipService;

    protected final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void test_getSeaepNA(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        String seaepNa = idpConfigService.getSeaepNA();
//        assertEquals(IDP_SEA_EP_NA_DEFAULT, seaepNa);
        assertNotNull(seaepNa);
    }
    @Test
    public void test_getSeaepPort(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int seaepPort = idpConfigService.getSeaepPort();
        assertEquals(IDP_SEA_EP_PORT_DEFAULT, seaepPort);
    }

    @Test
    public void test_getFlowSoftTimeOut(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int softTimeOut = idpConfigService.getFlowSoftTimeOut();
        assertEquals(IDP_FLOW_SOFT_TIMEOUT_DEFAULT, softTimeOut);
    }


    @Test
    public void test_getCacheTimeOut(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int cacheTimeOut = idpConfigService.getCacheTimeOut();
        assertEquals(IDP_CACHE_TIMEOUT_DEFAULT, cacheTimeOut);
    }

    @Test
    public void test_getCacheUpdateIntv(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int cacheUpdateIntv = idpConfigService.getCacheUpdateIntv();
        assertEquals(IDP_CACHE_UPDATE_INTV_DEFAULT, cacheUpdateIntv);
    }

    @Test
    public void test_getSeaepTryMax(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int tryMax = idpConfigService.getSeaepTryMax();
        assertEquals(IDP_SEA_EP_TRY_MAX_DEFAULT, tryMax);
    }

    @Test
    public void test_getCacheHitCountAlert(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int hitCountAlert = idpConfigService.getCacheHitCountAlert();
        assertEquals(IDP_CACHE_HIT_COUNT_ALERT_DEFAULT, hitCountAlert);
    }


    @Test
    public void test_getSeaepTryIntv(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
        int tryIntv = idpConfigService.getSeaepTryIntv();
        assertEquals(IDP_SEA_EP_TRY_INTV_DEFAULT, tryIntv);
    }


    @Test
    public void test_handleConfig(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        idpConfigService.init(deviceService, mastershipService);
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
        System.out.println(jsonNode);
        if (jsonNode.isObject()) {
            idpConfigService.handleConfig(jsonNode);

            String seaepNaResult = idpConfigService.getSeaepNA();
//            IpAddress ipAddress = IpAddress.valueOf("240e:e9:b804:4::11:5");
            assertEquals("240e:e9:b804:4::11:5", seaepNaResult);
            int seaepPortResult = idpConfigService.getSeaepPort();
            assertEquals(10090, seaepPortResult);
        }
    }
}
