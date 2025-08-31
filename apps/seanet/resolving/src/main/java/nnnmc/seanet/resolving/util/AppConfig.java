package nnnmc.seanet.resolving.util;

import org.onlab.packet.IpAddress;

/**
 * @author puhaiyang
 * @since 2022/12/6 21:43
 * AppConfig
 */
public class AppConfig {
    /**
     * 解析系统server的ip
     */
    public static String resolvingServerIp;
    /**
     * 解析系统server的端口
     */
    public static Integer resolvingServerPort;
    /**
     * 请求客户端UDP端口
     */
    public static Integer resolvingClientPort;
    /**
     * EID名称
     */
    public static String eidName;
    /**
     * CID名称,int
     */
    public static Integer cidName;
    /**
     * 查询解析系统的间隔秒数
     */
    public static Integer resolvingQueryInterval;

    /**
     * 根据Ip地址获取eid+cid+na的注册标识符号
     *
     * @param ipaddr       向解析系统注册的IP地址
     * @return  注册唯一标识
     */
    public static byte[] genEidCidNa(IpAddress ipaddr) {
        //20+32+16
        byte[] eidCidNaBytes = new byte[68];
        //EID
        byte[] eidBytes = AppConfig.eidName.getBytes();
        System.arraycopy(eidBytes, 0, eidCidNaBytes, 0, eidBytes.length);
        //CID
        byte[] cidBytes = ByteUtil.integerToBytes(AppConfig.cidName);
        System.arraycopy(cidBytes, 0, eidCidNaBytes, 32, cidBytes.length);
        //NA
        byte[] ipaddrBytes = ipaddr.getIp6Address().toOctets();
        System.arraycopy(ipaddrBytes, 0, eidCidNaBytes, 52, ipaddrBytes.length);

        return eidCidNaBytes;
    }
}
