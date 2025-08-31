package nnnmc.seanet.controller.pofperf.testcase;


import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import nnnmc.seanet.controller.pofperf.testcase.utils.ByteUtil;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpAddress.Version;
import org.onosproject.net.DeviceId;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @data 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class TestNAResolve {
  private static  String naServer = "192.168.140.202";
  private static  String regNa = "fe80::cc34:84d3:f4d9:8236";
  private  static  String eid = "SEANET-COVERT";
  private static int naServerPort = 10090;


  private final static byte ResolveTypeReg = 11;
  private final static byte ResolveTypeRegResp = 12;
  private final static byte ResolveTypeQuery = 13;
  private final static byte ResolveTypeQueryResp = 14;
  private final static byte ResolveTypeCancel = 15;
  private final static byte ResolveTypeCancelResp = 16;
  public   static  byte[] getQueryData(String eid){
    // 请求类型
    byte[] reqType = new byte[1];
    reqType[0] = ResolveTypeQuery;
    // 请求类型
    byte[] remote = new byte[]{0};
    byte[] queryType = new byte[]{0};
    byte[] tlvLength = new byte[]{0,0};
//      remote[0] = 0;
    // 请求id

    // eid
    byte[] eidBytes = new byte[20];
    byte[] eidByte = eid.getBytes(StandardCharsets.UTF_8);
    System.arraycopy(eidByte, 0,eidBytes,0,eidByte.length);
    // cid
    byte[] cidByte = new byte[32];
    int t = (int)(new Date().getTime()/1000);
    System.out.println("当前时间");
    System.out.println(t);
    System.out.println(Arrays.toString(ByteUtil.int2Hbytes(t)));

    return ByteUtil.concatBytes(
        reqType,
        remote,
        queryType,
        tlvLength,
        ByteUtil.int2Hbytes(t),
        eidBytes,
        cidByte,
        ByteUtil.int2Hbytes(t)
    );
  }
  public static  byte[] sendReq(byte[] data){
    try {
      // 创建DatagramSocket对象
      DatagramSocket socket = new DatagramSocket();

      // 准备要发送的数据


      // 创建要发送的数据包
      InetAddress address = InetAddress.getByName(naServer);
      // 发送数据包
      // 创建接收的数据包
      byte[] inBuff = new byte[100];
      DatagramPacket inPacket = new DatagramPacket(inBuff, inBuff.length);
      DatagramPacket outPacket = new DatagramPacket(data, data.length, address, naServerPort);

      socket.setSoTimeout(50000);
      socket.send(outPacket);
      socket.receive(inPacket);
      // 关闭socket
      socket.close();
      System.out.println("获取到的解析数据为:");
//      System.out.println(inBuff);
      System.out.println(Arrays.toString(inBuff));
      return inBuff;


    } catch (Exception e) {
      e.printStackTrace();
    }
    return  new byte[0];
  }
  public static void query(){
    byte[] data = getQueryData(eid);
    System.out.println("查询请求数据：");
    System.out.println(data);
    System.out.println(Arrays.toString(data));
    byte[]  inBuff = sendReq(data);
    if (inBuff[0] != ResolveTypeQueryResp){
      System.out.println("响应类型不对应该影响返回查询影响类型"+ ResolveTypeQueryResp+"但是实际值为："+ inBuff[0]);
    }
    if (inBuff[1] != 1){
      System.out.println("查询失败");
    }else{
      System.out.println("查询成功");
    }
//      5+8
    byte[] t =new byte[4];
    System.arraycopy(inBuff,5, t,0,4 );
    System.out.println("req id");
    System.out.println(Arrays.toString(t));
    int req = ByteUtil.hbytes2int(t);
    System.out.println(req);
    byte[] num =new byte[2];
    System.arraycopy(inBuff,13, num,0,2 );
    short numResult = ByteUtil.hbytes2Short(num);

    System.out.println("获取到的解析数量为："+numResult);
  }
  public static byte[] getRegData(String eid, IpAddress na){
    // 请求类型
    byte[] regType = new byte[1];
    regType[0] = ResolveTypeReg;
    // eid
    byte[] eidBytes = new byte[20];
    byte[] eidByte = eid.getBytes(StandardCharsets.UTF_8);
    System.arraycopy(eidByte, 0,eidBytes,0,eidByte.length);
    // cid
    byte[] cidByte = new byte[32];
    // na地址
    byte[] ipv6Bytes;
    ipv6Bytes = na.toOctets();
    byte[] latency =new byte[]{1};
    byte[] ttl =new byte[]{(byte)0xff};
    byte[] mFlag =new byte[]{1};
    long t = System.currentTimeMillis()/1000;
    int nowTime = (int)t;
    return ByteUtil.concatBytes(
        regType,
        ByteUtil.int2Hbytes(nowTime),
        eidBytes,
        cidByte,
        ipv6Bytes,
        latency,
        ttl,
        mFlag,
        ByteUtil.int2Hbytes(nowTime),
        new byte[2]);
  }
  public static  void reg(){
    byte[] data = getRegData(eid, IpAddress.valueOf(regNa));
    System.out.println("注册数据");
    System.out.println(Arrays.toString(data));
    byte[]  inBuff = sendReq(data);
    if (inBuff[0] != ResolveTypeRegResp){
      System.out.println("响应类型不对应该影响返回查询影响类型"+ResolveTypeRegResp+"但是实际值为" + inBuff[0]);
    }
    if (inBuff[5] != 1){
      System.out.println("注册失败");
    }else{
      System.out.println("注册成功");
    }
  }
  public static  void unReg(){
    byte[] data = getUnRegData(eid, IpAddress.valueOf(regNa));
    System.out.println("注销数据");
    System.out.println(Arrays.toString(data));
    byte[]  inBuff = sendReq(data);
    if (inBuff[0] != ResolveTypeCancelResp){
      System.out.println("响应类型不对应该影响返回查询影响类型"+ResolveTypeCancelResp+"但是实际值为" + inBuff[0]);
    }
    if (inBuff[5] != 1){
      System.out.println("注销失败");
    }else{
      System.out.println("注销成功");
    }
    byte[] t =new byte[4];
    System.arraycopy(inBuff,1, t,0,4 );
    System.out.println("unReg resp id:"+ByteUtil.hbytes2int(t));
  }
  public static  byte[] getUnRegData(String eid, IpAddress na){
    byte[] reqType = {ResolveTypeCancel};
    byte[] pad = new byte[]{0};
    int t = (int)(new Date().getTime()/1000);
    System.out.println("unReg req id:"+t);
    byte[] eidBytes = new byte[20];
    byte[] eidByte = eid.getBytes(StandardCharsets.UTF_8);
    System.arraycopy(eidByte, 0,eidBytes,0,eidByte.length);
    byte[] cidByte = new byte[32];
    byte[] ipv6Bytes;
    ipv6Bytes = na.toOctets();
    return ByteUtil.concatBytes(
        reqType,
        ByteUtil.int2Hbytes(t),
        pad,
        eidBytes,
        cidByte,
        ipv6Bytes,
        ByteUtil.int2Hbytes(t)
    );
  }
  public static void main(String[] args) {
//    reg();
//    query();
//    unReg();
//    byte[] src = new byte[]{14, 1, 0, 1, 0, 101, 94, -79, 86, };
//    ByteBuffer buffer = ByteBuffer.wrap(src,0,9);
//    System.out.println(buffer.toString());
//    byte[] requestId = new byte[9];
////    buffer.
//    requestId = buffer.array();
//    buffer.get(requestId,0,4);
//    for (byte b:requestId){
//      System.out.println(b);
//    }
//    int reqId = ByteUtil.hbytes2int(requestId);
//    System.out.println(reqId);
//    int timestamp =(int) (new Date().getTime()/1000);
//    long t = timestamp*1000;
//    Date date = new Date(t); // 创建一个Date对象，传入时间戳作为参数
//    System.out.println(date);
//    IpAddress address = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
//    ad
//    InetAddress inetAddress;
//
//    inetAddress = address.toInetAddress();
//    for(byte b: inetAddress.getAddress()){
//      System.out.println(b);
//    }

    Map<String, IpAddress> deviceMap =  new HashMap<>();

    System.out.println(deviceMap.get("1")==null);
  }
}
