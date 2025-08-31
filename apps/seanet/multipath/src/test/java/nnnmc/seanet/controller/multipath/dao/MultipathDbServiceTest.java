package nnnmc.seanet.controller.multipath.dao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MiddleNodeResolve;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;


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
public class MultipathDbServiceTest {

    private static final Map<String, Set<Object>> db = new ConcurrentHashMap<>();

    @Mock(type = MockType.NICE)
    IDatabase database;


    private void initMock() {
        EasyMock.expect(database.insert(EasyMock.anyObject(),EasyMock.anyObject())).andAnswer(() -> {
            Object[] args = EasyMock.getCurrentArguments();
            String collection = (String) args[0];
            db.compute(collection,(key,value)->{
                if (value==null){
                    value = new HashSet<>();
                }
                value.add(args[1]);
                return value;
            });
            return true;
        }).anyTimes();
        EasyMock.expect(database.query(EasyMock.anyObject(),EasyMock.anyObject())).andAnswer(() -> {
            Object[] args = EasyMock.getCurrentArguments();
            String collection = (String) args[0];
            Set<Object> result = db.get(collection);
            if (result == null){
                result = new HashSet<>();
            }
            List<Map<String, Object>> r =  new ArrayList<>();
            Map<String, Object> filter = (Map<String, Object>) args[1];
            result.forEach(
                    obj->{
                        if (Objects.isNull(filter) || filter.isEmpty()){
                            r.add((Map<String, Object>)obj);
                        }else {
                            if("multipath_middle_node_resolve".equals(collection)){
                                if(((Map<String, Object>)obj).get("sourceDstPe").equals(((Map<String, Object>)obj).get("sourceDstPe"))){
                                    r.add((Map<String, Object>)obj);
                                }
                            }
                            if("multipath_relay_device".equals(collection)){
                                if(((Map<String, Object>)obj).get("deviceId").equals(((Map<String, Object>)obj).get("deviceId"))){
                                    r.add((Map<String, Object>)obj);
                                }
                            }
                        }

                    }
            );
            return r;
        }).anyTimes();
        EasyMock.expect(database.delete(EasyMock.anyObject(),EasyMock.anyObject())).andAnswer(() -> {
            Object[] args = EasyMock.getCurrentArguments();
            String collection = (String) args[0];
            Set<Object> result = db.get(collection);
            if (result == null){
                result = new HashSet<>();
            }
            Map<String, Object> filter = (Map<String, Object>) args[1];
            if (Objects.isNull(filter) || filter.isEmpty()){
                result.clear();
                db.put(collection,result);
            }else {
                Set<Object> removeResult = new HashSet<>();
                result.forEach(
                        obj->{
                            if("multipath_middle_node_resolve".equals(collection)){
                                if(((Map<String, Object>)obj).get("sourceDstPe").equals(((Map<String, Object>)obj).get("sourceDstPe"))){
                                    removeResult.add(obj);
                                }
                            }
                            if("multipath_relay_device".equals(collection)){
                                if(((Map<String, Object>)obj).get("deviceId").equals(((Map<String, Object>)obj).get("deviceId"))){
                                    removeResult.add(obj);
                                }
                            }

                        }
                );
                result.removeAll(removeResult);
                db.put(collection,result);
            }
            return 1L;
        }).anyTimes();
        EasyMock.expect(database.update(EasyMock.anyObject(),EasyMock.anyObject(),EasyMock.anyObject())).andAnswer(() -> {
            Object[] args = EasyMock.getCurrentArguments();
            String collection = (String) args[0];
            db.compute(collection,(key,value)->{
                if (value==null){
                    value = new HashSet<>();
                    return value;
                }
                Map<String, Object> objFilter = (Map<String, Object>) args[1];
                if("multipath_relay_device".equals(collection)){
                    Set<Object> old = value.stream().filter((obj)->{
                        return  ((Map<String, Object>)obj).get("deviceId").equals(objFilter.get("deviceId"));
                    }).collect(Collectors.toSet());
                    value.removeAll(old);
                    Map<String, Object> obj = (Map<String, Object>) args[2];
                    obj.put("deviceId",objFilter.get("deviceId"));
                    value.add(obj);
                    return value;
                }
                if("multipath_middle_node_resolve".equals(collection)){
                    Set<Object> old = value.stream().filter((obj)->{
                        return  ((Map<String, Object>)obj).get("sourceDstPe").equals(objFilter.get("sourceDstPe"));
                    }).collect(Collectors.toSet());
                    value.removeAll(old);
                    Map<String, Object> obj = (Map<String, Object>) args[2];
                    obj.put("sourceDstPe",objFilter.get("sourceDstPe"));
                    value.add(obj);
                    return value;
                }
                return value;
            });
            return 1L;
        }).anyTimes();



        EasyMock.verify();
        EasyMock.replay(database);
    }
    @Test
    public void test_addRelayDevice_update(){
        initMock();
        String deviceIdStr = "pof:0000000000000001";
        String seaId = "d6fcbe8495089d7525882f7a84b12e80e1ab8c46";
        MultipathDbService multipathDbService = MultipathDbService.instance(database);
        multipathDbService.addRelayDevice(deviceIdStr,seaId);
        System.out.println(db);
        Assert.assertTrue(db.keySet().contains("multipath_relay_device"));
        String seaId1 = "d6fcbe8495089d7525882f7a84b12e80e1ab8c47";
        multipathDbService.updateRelayDevice(deviceIdStr,seaId1);
        System.out.println(db);
        Map<String, Object> result = new HashMap<>();
        result.put("deviceId", deviceIdStr);
        result.put("SEAID", seaId1);
        Assert.assertTrue(db.get("multipath_relay_device").contains(result));

        System.out.println(multipathDbService.getAllRelayDevice());

        Assert.assertTrue(multipathDbService.getAllRelayDevice().keySet().contains(deviceIdStr));

        multipathDbService.deleteAllRelayDevice();

        Assert.assertTrue(db.get("multipath_relay_device").isEmpty());

    }

    @Test
    public void test_delete() {
        initMock();
        String deviceIdStr = "pof:0000000000000001";
        String seaId = "d6fcbe8495089d7525882f7a84b12e80e1ab8c46";
        MultipathDbService multipathDbService = MultipathDbService.instance(database);
        multipathDbService.addRelayDevice(deviceIdStr, seaId);
        multipathDbService.deleteRelayDevice(DeviceId.deviceId(deviceIdStr));
        Assert.assertFalse(multipathDbService.getAllRelayDevice().keySet().contains(deviceIdStr));

    }


    @Test
    public void test_getRelayDeviceSeaIdInfo(){
        initMock();
        String deviceIdStr = "pof:0000000000000001";
        String seaId = "d6fcbe8495089d7525882f7a84b12e80e1ab8c46";
        MultipathDbService multipathDbService = MultipathDbService.instance(database);
        multipathDbService.addRelayDevice(deviceIdStr, seaId);
        String seaIdResult = multipathDbService.getRelayDeviceSeaIdInfo(deviceIdStr);
        Assert.assertEquals(seaId,seaIdResult);
    }

    @Test
    public void test_addMiddleNodeResolveConfig(){
        initMock();
        MultipathDbService multipathDbService = MultipathDbService.instance(database);
        String sourceDstPe = "pof:0000000000000001,pof:0000000000000002";
        String seaepLevel1NaStr = "2001:2000:200:beef::219";
        String seaepLevel1PortStr = "10061";
        multipathDbService.addMiddleNodeResolveConfig(sourceDstPe,seaepLevel1NaStr,seaepLevel1PortStr);
        System.out.println(db);
        Assert.assertFalse(db.get("multipath_middle_node_resolve").isEmpty());
        MiddleNodeResolve middleNodeResolve =  multipathDbService.getMiddleNodeResolveConfig(sourceDstPe);
        Assert.assertEquals(sourceDstPe,middleNodeResolve.getSourceDstPe());
        Assert.assertEquals(seaepLevel1NaStr,middleNodeResolve.getSeaepLevel1Na());
        Assert.assertEquals(seaepLevel1PortStr,middleNodeResolve.getSeaepLevel1Port());


        String seaepLevel1NaStr1 = "2001:2000:200:beef::222";
        String seaepLevel1PortStr1 = "10090";
        multipathDbService.updateMiddleNodeResolveConfig(sourceDstPe,seaepLevel1NaStr1,seaepLevel1PortStr1);
        MiddleNodeResolve middleNodeResolve1=  multipathDbService.getMiddleNodeResolveConfig(sourceDstPe);
        Assert.assertEquals(sourceDstPe,middleNodeResolve1.getSourceDstPe());
        Assert.assertEquals(seaepLevel1NaStr1,middleNodeResolve1.getSeaepLevel1Na());
        Assert.assertEquals(seaepLevel1PortStr1,middleNodeResolve1.getSeaepLevel1Port());


        Assert.assertFalse(multipathDbService.getAllMiddleNodeResolve().isEmpty());
        Assert.assertTrue(multipathDbService.isMiddleSeaep(IpAddress.valueOf(seaepLevel1NaStr1)));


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
            ObjectNode config = (ObjectNode) jsonNode;
            AppConfig.parseRemoteConfig(config);
        }

        Assert.assertTrue(multipathDbService.isSourceSeaep(IpAddress.valueOf("240e:e9:b804:4::11:5")));
        Assert.assertTrue(multipathDbService.isDstSeaep(IpAddress.valueOf("240e:e9:b804:4::11:5")));

        Assert.assertTrue(multipathDbService.getSrcPeDevice().contains("pof:0000000000000001"));
        Assert.assertTrue(multipathDbService.getDstPeDevice().contains("pof:0000000000000002"));
        multipathDbService.deleteMiddleNodeResolve(sourceDstPe);
        Assert.assertTrue(db.get("multipath_middle_node_resolve").isEmpty());
    }
}
