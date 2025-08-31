package nnnmc.seanet.stealth.db;


import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;

import java.util.*;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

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
public class StealthDaoServiceImplTest {

    private String STEALTH_SEA_ID_DEFAULT = "59acc53a05802a08ff27bad92f830efc0aaca5ca";

    @Mock(type = MockType.NICE)
    IDatabase iDataBase;


    String testSeaIdKey = "testSeaId";

    Map<String, Object> testMap = null;

    @Before
    public void setUp(){
        EasyMock.expect(iDataBase.delete(EasyMock.anyString(),EasyMock.anyObject())).andAnswer(() -> {
            return 0L;
        }).anyTimes();
        EasyMock.expect(iDataBase.query(EasyMock.anyString(),EasyMock.anyObject())).andAnswer(() -> {
            List<Map<String, Object>> lists = new ArrayList<>();
            Object[] arguments = EasyMock.getCurrentArguments();
            Map<String, Object> queryMap = (Map<String, Object>) arguments[1];
            if (!queryMap.isEmpty() && queryMap.get(StealthDao.KEY_SEA_ID) == testSeaIdKey){
                lists.add(testMap);
            }else {
                Map<String, Object> map= new HashMap<>();
                map.put(StealthDao.KEY_SEA_ID, STEALTH_SEA_ID_DEFAULT);
                map.put(StealthDao.KEY_IPS, "fe80::cc34:84d3:f4d9:8236");
                lists.add(map);
            }
            return lists;

        }).anyTimes();

        EasyMock.expect(iDataBase.insert(EasyMock.anyString(),EasyMock.anyObject())).andAnswer(() -> {
            Object[] arguments = EasyMock.getCurrentArguments();
            Map<String, Object> map = (Map<String, Object>) arguments[1];
            if (map.get(StealthDao.KEY_SEA_ID) == testSeaIdKey){
                testMap=map;
            }
            return true;

        }).anyTimes();

        EasyMock.expect(iDataBase.update(EasyMock.anyString(),EasyMock.anyObject(),EasyMock.anyObject())).andAnswer(() -> {
            Object[] arguments = EasyMock.getCurrentArguments();
            Map<String, Object> fileterMap = (Map<String, Object>) arguments[1];
            if (fileterMap.get(StealthDao.KEY_SEA_ID) == testSeaIdKey){
                testMap=(Map<String, Object>) arguments[2];
            }
            return 0L;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(iDataBase);
    }

    @Test
    public void test_delete(){
        StealthDaoServiceImpl stealthDaoService = new StealthDaoServiceImpl(iDataBase);
        stealthDaoService.delete(STEALTH_SEA_ID_DEFAULT);
    }

    @Test
    public void test_query(){
        StealthDaoServiceImpl stealthDaoService = new StealthDaoServiceImpl(iDataBase);
        StealthDao result = stealthDaoService.query(STEALTH_SEA_ID_DEFAULT);
        assertNotNull(result);

        assertEquals(STEALTH_SEA_ID_DEFAULT,result.getSeaId());
        assertEquals(true,result.getIpAddressSet().contains(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236")));

    }

    @Test
    public void test_insert(){
        StealthDaoServiceImpl stealthDaoService = new StealthDaoServiceImpl(iDataBase);
        Set<IpAddress> ipAddressSet = new HashSet<>();
        ipAddressSet.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));
        StealthDao daoObj = new StealthDao(testSeaIdKey, ipAddressSet);
        stealthDaoService.insert(daoObj);
        // 查询出来
        StealthDao resultDaoObj = stealthDaoService.query(testSeaIdKey);
        assertNotNull(resultDaoObj);
        assertEquals(testSeaIdKey,resultDaoObj.getSeaId());
        assertEquals(true,resultDaoObj.getIpAddressSet().contains(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236")));
    }


    @Test
    public void test_update(){
        StealthDaoServiceImpl stealthDaoService = new StealthDaoServiceImpl(iDataBase);
        Set<IpAddress> ipAddressSet = new HashSet<>();
        ipAddressSet.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));
        StealthDao daoObj = new StealthDao(testSeaIdKey, ipAddressSet);
        stealthDaoService.insert(daoObj);

        ipAddressSet.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8237"));
        StealthDao daoObj1 = new StealthDao(testSeaIdKey, ipAddressSet);
        stealthDaoService.update(daoObj1);
        // 查询出来
        StealthDao resultDaoObj = stealthDaoService.query(testSeaIdKey);
        assertNotNull(resultDaoObj);
        assertEquals(testSeaIdKey,resultDaoObj.getSeaId());
        assertEquals(true,resultDaoObj.getIpAddressSet().contains(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8237")));
    }

}




