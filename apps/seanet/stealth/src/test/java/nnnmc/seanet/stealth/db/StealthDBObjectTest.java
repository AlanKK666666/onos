package nnnmc.seanet.stealth.db;



import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;


import java.util.*;

import static org.junit.Assert.assertEquals;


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
public class StealthDBObjectTest {

    @Test
    public void test_valueOf(){
        String ips = "fe80::cc34:84d3:f4d9:8236,fe80::cc34:84d3:f4d9:8237";
        String seaId = "testSeaID";
        Map<String, Object> map = new HashMap<>();
        map.put(StealthDao.KEY_IPS, ips);
        map.put(StealthDao.KEY_SEA_ID, seaId);
        StealthDao obj = StealthDao.valueOf(map);
        Set<IpAddress> tmpSet = new HashSet<>();
        for (String ipStr: ips.split(",")){
            tmpSet.add(IpAddress.valueOf(ipStr));
        }

        assertEquals(tmpSet, obj.getIpAddressSet());
        assertEquals(seaId, obj.getSeaId());
    }


    @Test
    public void test_listOf(){
        String ips = "fe80::cc34:84d3:f4d9:8236,fe80::cc34:84d3:f4d9:8237";
        String seaId = "testSeaID";
        Map<String, Object> map = new HashMap<>();
        map.put(StealthDao.KEY_IPS, ips);
        map.put(StealthDao.KEY_SEA_ID, seaId);
        List<Map<String, Object>> listMap = new ArrayList<>();
        listMap.add(map);
        List<StealthDao> objs = StealthDao.listOf(listMap);
        int size = Optional.of(objs).map(List::size).orElse(0);
        assertEquals(1, size);

        Set<IpAddress> tmpSet = new HashSet<>();
        for (String ipStr: ips.split(",")){
            tmpSet.add(IpAddress.valueOf(ipStr));
        }


        assertEquals(tmpSet, objs.stream().findFirst().get().getIpAddressSet());
        assertEquals(seaId, objs.stream().findFirst().get().getSeaId());
    }


    @Test
    public void test_toMap(){
        String ips = "fe80::cc34:84d3:f4d9:8236,fe80::cc34:84d3:f4d9:8237";
        String seaId = "testSeaID";
        Map<String, Object> map = new HashMap<>();
        map.put(StealthDao.KEY_IPS, ips);
        map.put(StealthDao.KEY_SEA_ID, seaId);
        StealthDao obj = StealthDao.valueOf(map);
        Map<String, Object> result = obj.toMap();
        Set<String> ipSet = new HashSet<>(Arrays.asList(ips.split(",")));

        Set<String> ipSetResult = new HashSet<>();
        for (String ipStr: ((String)result.get(StealthDao.KEY_IPS)).split(",")){
            ipSetResult.add(ipStr);
        }

        assertEquals(ipSet,ipSetResult);
        assertEquals(result.get(StealthDao.KEY_SEA_ID), seaId);
    }

}

