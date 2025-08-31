package nnnmc.seanet.stealth.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import nnnmc.seanet.stealth.config.StealthConfigObject;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.cfg.ConfigService;
import org.onosproject.net.Device;

import java.util.*;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.STEALTH_CONFIG_COMMON_KEY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;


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
public class StealthConfigListenerTest {

    @Mock(type = MockType.NICE)
    ConfigService configService;

    @Mock(type = MockType.NICE)
    StealthFlowRuleService stealthFlowRuleService;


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


        EasyMock.verify();
        EasyMock.replay(configService,stealthFlowRuleService);
    }




    @Test
    public void  test_commonConfig(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                null,null,null,null, null,stealthFlowRuleService,
                null,configService);

        assertEquals("240e:e9:b804:4::11:5",stealthConfigServer.getSeaepNa());
        System.out.println(stealthConfigServer.getSeaepPort());
        assertTrue(10090 == stealthConfigServer.getSeaepPort());
    }

    @Test
    public void  test_stealthConfig(){
        initMock();
        StealthConfigServerImpl stealthConfigServer = StealthConfigServerImpl.getStealthConfigServer(
                null,null,null,null, null,stealthFlowRuleService,
                null,configService);
        assertTrue(stealthConfigServer.getSeaIds().contains("59acc53a05802a08ff27bad92f830efc0aaca5ca"));

    }
}
