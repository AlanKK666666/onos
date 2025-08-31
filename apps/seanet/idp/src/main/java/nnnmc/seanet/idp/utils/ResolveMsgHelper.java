package nnnmc.seanet.idp.utils;


import org.onlab.packet.IpAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static nnnmc.seanet.idp.utils.ByteUtil.hexToByteArray;
import static nnnmc.seanet.idp.utils.ByteUtil.bytesToHexString;

/**
 *
 * 解析消息封装和解封
 *
 * @author liqiang
 * @date 2023/11/22
 *
 **/
public class ResolveMsgHelper {
    private final static Logger log = LoggerFactory.getLogger(ResolveMsgHelper.class);

    // 解析请求和响应的类型
    public final static byte ResolveTypeReg = 11;
    public final static byte ResolveTypeRegResp = 12;
    public final static byte ResolveTypeQuery = 13;
    public final static byte ResolveTypeQueryResp = 14;

    public final static byte ResolveTypeCancel = 15;
    public final static byte ResolveTypeCancelResp = 16;

    // 增强解析
    public final static byte ResolveEnhance1TypeReg = 111;
    public final static byte ResolveEnhance1TypeRegResp = 112;
    public final static byte ResolveEnhance1TypeQuery = 113;
    public final static byte ResolveEnhance1TypeQueryResp = 114;
    public final static byte ResolveEnhance1TypeCancel = 115;
    public final static byte ResolveEnhance1TypeCancelResp = 116;


    // 解析响应ok为1
    public final static byte ResolveStatusOk = 1;
    public final static byte ResolveStatusParameterFalse = 2;
    public final static byte ResolveStatusInnerFalse = 3;
    public final static byte ResolveStatusMemoryOut = 4;
    public final static byte ResolveStatusOtherFalse = 5;
    public final static byte ResolveStatusNotExist = 6;

    private final static int RESOLVE_RESP_MIN_DATA_LENGTH = 10;

    /**
     * 查询的数据请求体封装
     *
     * @param t 当前时间
     * @param eid  需要查询的eid
     * @return byte[] 封装好的数据
     */
    public   static  byte[] getQueryData(int t, String eid, int seaepLevel){
        // 请求类型
        byte[] reqType = new byte[1];
        reqType[0] = ResolveTypeQuery;
        if (seaepLevel == 1){
            reqType[0] = ResolveEnhance1TypeQuery;
        }
        // 请求类型
        byte[] remote = new byte[]{0};
        byte[] queryType = new byte[]{0};
        byte[] tlvLength = new byte[]{0,0};
        byte[] eidBytes = hexToByteArray(eid);
        // cid
        byte[] cidByte = new byte[32];

        return ByteUtil.concatBytes(
                reqType,
                remote,
                queryType,
                tlvLength,
                ByteUtil.int2Hbytes(t),
                eidBytes,
                cidByte,
                ByteUtil.int2Hbytes((int)((System.currentTimeMillis()/1000)& 0x7FFFFFFF))
        );
    }

    // 使用当前时间作为请求id
    public static int newReqId(){
        return new Random().nextInt();
    }

    /**
     * 获取响应的状态
     *
     * @param b 请求返回的数据
     * @return byte 响应的状态
     */
    public static byte responseStatus(byte[] b){
        if (b.length<RESOLVE_RESP_MIN_DATA_LENGTH){
            log.error("get response status by resolve data:{} err",b);
            return 0;
        }
        if (b[0] == ResolveTypeQueryResp || b[0] == ResolveEnhance1TypeQueryResp){
            return b[1];
        }else {
            return b[5];
        }
    }

    /**
     * 获取响应的请求id
     *
     * @param b 请求返回的数据
     * @return byte 当前响应的请求id
     */
    public static int getRespReqId(byte[] b){
        byte[] t = new byte[4];
        if (b.length<RESOLVE_RESP_MIN_DATA_LENGTH){
            log.error("get req id by resolve response data:{} err",b);
            return 0;
        }
        if (b[0] == ResolveTypeQueryResp || b[0] == ResolveEnhance1TypeQueryResp){
            System.arraycopy(b,5,t,0,4);
        }else {
            System.arraycopy(b,1,t,0,4);
        }
        return ByteUtil.hBytes2int(t);
    }

    /**
     * 获取响应的ip集合
     *
     * @param data 请求返回的数据
     * @return Set<IpAddress> 当前响应的ip的集合
     */
    public  static Set<IpAddress> parseIpAddress(byte[] data){
        byte[] respNum = new byte[2];
        System.arraycopy(data,13,respNum,0,2);
        // 获取返回的解析包含的数量
        short ipNum = ByteUtil.hBytes2Short(respNum);
        if (ipNum ==0){
            return new HashSet<>();
        }
        int index = 15;
        Set<IpAddress>  result = new HashSet<>();
        try {
            // 存储索引
            for (int i = 0; i < ipNum; i++) {
                byte[] tmp = new byte[16];
                System.arraycopy(data,index+20,tmp,0,16);
                index += 36;
                result.add(IpAddress.valueOf(IpAddress.Version.INET6,tmp));

            }
        }catch (Exception e){
            log.error("get resolve data:{} ip error:{}", data, e);
        }

        return result;
    }

    public  static byte[] parseSeaId2Bytes(byte[] data){
        byte[] respNum = new byte[2];
        System.arraycopy(data,13,respNum,0,2);
        // 获取返回的解析包含的数量
        short ipNum = ByteUtil.hBytes2Short(respNum);
        if (ipNum ==0){
            return null;
        }
        int index = 15;
        byte[] result = new byte[20];
        System.arraycopy(data,index,result,0,20);
        return result;
    }
    public  static String parseSeaId2HexString(byte[] data){
        byte[] result = parseSeaId2Bytes(data);
        if (result == null){
            return null;
        }
        return bytesToHexString(result);
    }


    public static boolean hasMore(byte[] data){
        return data[4] != 0;
    }
}
