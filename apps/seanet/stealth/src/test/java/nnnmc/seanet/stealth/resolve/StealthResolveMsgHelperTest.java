package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.utils.ByteUtil;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;

import java.nio.charset.StandardCharsets;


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
public class StealthResolveMsgHelperTest {
    private String STEALTH_SEA_ID_DEFAULT = "59acc53a05802a08ff27bad92f830efc0aaca5ca";
    public static byte[] hexStringToByteArray(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i+1), 16));
        }
        return data;
    }

    @Test
    public void  test_getUnRegData(){
        String hexSeaId = "ffffffff2400dd01103720220001004100000002";
        String seaId = new String(hexStringToByteArray(hexSeaId), StandardCharsets.UTF_8);
        IpAddress ipAddress = IpAddress.valueOf(IpAddress.Version.INET6,hexStringToByteArray("200110010200beef0000000000000003"));

        int reqId = 110;
        byte[] reqData =  StealthResolveMsgHelper.getUnRegData(reqId,STEALTH_SEA_ID_DEFAULT, ipAddress, 0);
        // 判断请求类型
        assertEquals(StealthResolveMsgHelper.ResolveTypeUnReg,reqData[0]);
        // 判断请求id
        byte[] reqIdResult = new byte[4];
        System.arraycopy(reqData, 1, reqIdResult,0,4);
        assertEquals(reqId,ByteUtil.hBytes2int(reqIdResult));
        // 判断类型0
        assertEquals(0x00,reqData[5]);
        // 判断ip
        byte[] ipResult = new byte[16];
        System.arraycopy(reqData, 6+20+32, ipResult,0,16);
        assertEquals(ipAddress, IpAddress.valueOf(IpAddress.Version.INET6,ipResult));
    }

    @Test
    public void test_getQueryData(){
        int reqId = 999966;
        int remoteType = 0;
        byte[] reqData =  StealthResolveMsgHelper.getQueryData(reqId,STEALTH_SEA_ID_DEFAULT,0);
        // 判断请求类型
        assertEquals(StealthResolveMsgHelper.ResolveTypeQuery,reqData[0]);
        // remote type
        assertEquals(remoteType,reqData[1]);
        // queryType
        assertEquals(0,reqData[2]);

        // tlv 长度
        byte[] tlvLength = new byte[2];
        System.arraycopy(reqData, 2, tlvLength,0,2);
        assertEquals(0,ByteUtil.hBytes2Short(tlvLength));

        // 判断请求id
        byte[] reqIdResult = new byte[4];
        System.arraycopy(reqData, 5, reqIdResult,0,4);
        assertEquals(reqId,ByteUtil.hBytes2int(reqIdResult));

        // seaId
//        byte[] reqSeaId = new byte[20];
//        System.arraycopy(reqData, 9, reqSeaId,0,20);
//        String seaIdResult = new String(reqSeaId);
//        seaIdResult = seaIdResult.strip();
//        // 判断eid
//        assertTrue(seaIdResult.startsWith(STEALTH_SEA_ID_DEFAULT));

    }


    @Test
    public void test_getRegData(){
//        String hexSeaId = "ffffffff2400dd01103720220001004100000002";
//        String seaId = new String(hexStringToByteArray(hexSeaId), StandardCharsets.UTF_8);
        IpAddress ipAddress = IpAddress.valueOf(IpAddress.Version.INET6,hexStringToByteArray("200110010200beef0000000000000003"));
        int reqId = 66666;
        int ttl = 0x0f;
        byte[] reqData = StealthResolveMsgHelper.getRegData(reqId, STEALTH_SEA_ID_DEFAULT, ipAddress, ttl);
        assertEquals(StealthResolveMsgHelper.ResolveTypeReg, reqData[0]);
        // 判断请求id
        byte[] reqIdResult = new byte[4];
        System.arraycopy(reqData, 1, reqIdResult,0,4);
        assertEquals(reqId,ByteUtil.hBytes2int(reqIdResult));

        // seaId
        byte[] reqSeaId = new byte[20];
        System.arraycopy(reqData, 5, reqSeaId,0,20);
        String seaIdResult = new String(reqSeaId);
        seaIdResult = seaIdResult.strip();
        // 判断eid
//        assertTrue(seaIdResult.startsWith(STEALTH_SEA_ID_DEFAULT));


        // 判断ip
        byte[] ipResult = new byte[16];
        System.arraycopy(reqData, 5+20+32, ipResult,0,16);
        assertEquals(ipAddress, IpAddress.valueOf(IpAddress.Version.INET6,ipResult));

        // ttl
//        assertEquals(ttl, reqData[5+20+32+16+1]);
    }

    @Test
    public void test_newReqId(){
        assertTrue(StealthResolveMsgHelper.newReqId()!=0);
    }


    @Test
    public void test_responseStatus(){
        String respData = "0e010001004308b7593ab947320001ffffffff2400dd01103720220001004100000002200110010200beef0000000000000003";

        byte[] data = hexStringToByteArray(respData);
        for(byte b:data){
            System.out.println(b);
        }
        assertEquals(1,StealthResolveMsgHelper.responseStatus(data));
    }


    @Test
    public void test_getRespReqId(){
        String respData = "0e010001004308b7593ab947320001ffffffff2400dd01103720220001004100000002200110010200beef0000000000000003";

        byte[] data = hexStringToByteArray(respData);
        for(byte b:data){
            System.out.println(b);
        }
        byte[] reqId = new byte[]{67,8,-73,89};

        assertEquals(ByteUtil.hBytes2int(reqId),StealthResolveMsgHelper.getRespReqId(data));
    }


    @Test
    public void test_parseIpAddress(){
        String respData = "0e010001004308b7593ab947320001ffffffff2400dd01103720220001004100000002200110010200beef0000000000000003";
        IpAddress ipAddress = IpAddress.valueOf(IpAddress.Version.INET6,hexStringToByteArray("200110010200beef0000000000000003"));
        byte[] data = hexStringToByteArray(respData);
        assertEquals(StealthResolveMsgHelper.parseIpAddress(data).contains(ipAddress),true);

    }

    @Test
    public void test_parseSeaIdToString(){
        String respData = "0e010001004308b7593ab947320001ffffffff2400dd01103720220001004100000002200110010200beef0000000000000003";
        byte[] data = hexStringToByteArray(respData);
        String hexSeaId = "ffffffff2400dd01103720220001004100000002";
        assertEquals(new String(hexStringToByteArray(hexSeaId), StandardCharsets.UTF_8),StealthResolveMsgHelper.parseSeaIdToString(data));
    }

    @Test
    public void test_hasMore(){
        String respData = "0e010001004308b7593ab947320001ffffffff2400dd01103720220001004100000002200110010200beef0000000000000003";
        byte[] data = hexStringToByteArray(respData);
        assertEquals(false,StealthResolveMsgHelper.hasMore(data));
    }
}
