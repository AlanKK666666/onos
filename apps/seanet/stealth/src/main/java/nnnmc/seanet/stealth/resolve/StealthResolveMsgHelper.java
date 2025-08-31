package nnnmc.seanet.stealth.resolve;


import nnnmc.seanet.stealth.utils.ByteUtil;
import org.onlab.packet.IpAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.Random;
/**
 *
 * 解析消息封装和解封
 *
 * @author liqiang
 * @date 2023/11/22
 *
 **/
public class StealthResolveMsgHelper {
    // 解析请求和响应的类型
    public final static byte ResolveTypeReg = 11;
    public final static byte ResolveTypeRegResp = 12;
    public final static byte ResolveTypeQuery = 13;
    public final static byte ResolveTypeQueryResp = 14;

    public final static byte ResolveTypeUnReg = 15;
    public final static byte ResolveTypeUnRegResp = 16;
    // 解析响应ok为1
    public final static byte ResolveStatusTimeOut = 0;
    public final static byte ResolveStatusOk = 1;
    public final static byte ResolveStatusParameterFalse = 2;
    public final static byte ResolveStatusInnerFalse = 3;
    public final static byte ResolveStatusMemoryOut = 4;
    public final static byte ResolveStatusOtherFalse = 5;
    public final static byte ResolveStatusNotExist = 6;

    /**
     * 增强解析
     */
    public final static byte ResolveEnhance1TypeReg = 111;
    public final static byte ResolveEnhance1TypeRegResp = 112;
    public final static byte ResolveEnhance1TypeQuery = 113;
    public final static byte ResolveEnhance1TypeQueryResp = 114;
    public final static byte ResolveEnhance1TypeUnReg = 115;
    public final static byte ResolveEnhance1TypeUnRegResp = 116;


    /**
     * 注销的数据请求体封装
     *
     * @param t 当前时间
     * @param eid  需要注销eid
     * @param na   需要注销的地址
     * @return byte[] 封装好的数据
     */
    public static  byte[] getUnRegData(int t, String eid, IpAddress na, int seaepLevel){
      byte[] reqType = {ResolveTypeUnReg};
      if (seaepLevel==1){
          reqType[0] = ResolveEnhance1TypeUnReg;
      }
      byte[] pad = new byte[]{0};
      byte[] eidByte = ByteUtil.hex2Byte(eid);
      byte[] cidByte = new byte[32];
      byte[] ipv6Bytes;
      ipv6Bytes = na.toOctets();
      return ByteUtil.concatBytes(
          reqType,
          ByteUtil.int2Hbytes(t),
          pad,
          eidByte,
          cidByte,
          ipv6Bytes,
          ByteUtil.int2Hbytes((int)((System.currentTimeMillis()/1000)& 0x7FFFFFFF))
      );
    }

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
      byte[] eidByte = ByteUtil.hex2Byte(eid);
      // cid
      byte[] cidByte = new byte[32];

      return ByteUtil.concatBytes(
          reqType,
          remote,
          queryType,
          tlvLength,
          ByteUtil.int2Hbytes(t),
          eidByte,
          cidByte,
          ByteUtil.int2Hbytes((int)((System.currentTimeMillis()/1000)& 0x7FFFFFFF))
          );
    }
    public static byte[] getRegData(int t,String eid,IpAddress na, int seaepLevel){
        return getRegData(t, eid, na, 0xff, seaepLevel);
    }
    /**
     * 注册的数据请求体封装
     *
     * @param t 当前时间
     * @param eid  需要注册eid
     * @param na   需要注册的地址
     * @return byte[] 封装好的数据
     */
    public static byte[] getRegData(int t,String eid,IpAddress na, int ttl, int seaepLevel){
      // 请求类型
      byte[] regType = new byte[1];
      regType[0] = ResolveTypeReg;
      if (seaepLevel == 1){
          regType[0] = ResolveEnhance1TypeReg;
      }
      // eid
//      byte[] eidBytes = new byte[20];
      byte[] eidByte = ByteUtil.hex2Byte(eid);
//      System.arraycopy(eidByte, 0,eidBytes,0,eidByte.length);
      // cid
      byte[] cidByte = new byte[32];
      // na地址
      byte[] ipv6Bytes;
      ipv6Bytes = na.toOctets();
      byte[] latency =new byte[]{1};
      byte[] ttls =new byte[]{ (byte) (ttl & 0xff)};
      byte[] mFlag =new byte[]{1};
      return ByteUtil.concatBytes(
          regType,
          ByteUtil.int2Hbytes(t),
          eidByte,
          cidByte,
          ipv6Bytes,
          latency,
          ttls,
          mFlag,
          ByteUtil.int2Hbytes((int)((System.currentTimeMillis()/1000)& 0x7FFFFFFF)),
          new byte[2]);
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
        if (b[0]==ResolveTypeQueryResp || b[0] == ResolveEnhance1TypeQueryResp) {
            return b[1];
        }
        return b[5];
    }

    /**
     * 获取响应的请求id
     *
     * @param b 请求返回的数据
     * @return byte 当前响应的请求id
     */
    public static int getRespReqId(byte[] b){
        byte[] t = new byte[4];
        if (b[0] == ResolveTypeQueryResp || b[0] == ResolveEnhance1TypeQueryResp ){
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
        // 存储索引
        for (int i = 0; i < ipNum; i++) {
            byte[] tmp = new byte[16];
            System.arraycopy(data,index+20,tmp,0,16);
            index += 36;
            result.add(IpAddress.valueOf(IpAddress.Version.INET6,tmp));

        }
        return result;
    }

    public  static byte[] parseSeaIdToBytes(byte[] data){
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

    public  static String parseSeaIdToString(byte[] data){
        byte[] result = parseSeaIdToBytes(data);
        if (result == null){
            return null;
        }
        return new String(result, StandardCharsets.UTF_8);
    }


    public static boolean hasMore(byte[] data){
        return data[4] != 0;
    }
}
