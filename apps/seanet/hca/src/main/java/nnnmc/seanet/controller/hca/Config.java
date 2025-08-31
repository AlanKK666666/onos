package nnnmc.seanet.controller.hca;

import java.util.ArrayList;
import java.util.List;


public class Config {
	/**
	 * 中心控制器IP列表
	 */
	private  static List<String> controllerIps = new ArrayList<>();
	/**
	 * 中心控制器的端口
	 */
	private  static int controllerPort = 6643;
	/**
	 * 本地控制器core-ctl的IP地址
	 */
	private  static String localIp = "192.168.186.10";
	/**
	 * 本地控制器core-ctl的端口
	 */
	private  static int localPort = 6645;
	/**
	 * 本地控制器core-cfg的IP地址
	 */
	private  static String cfgIp = "192.168.186.10";
	
	public static List<String> getControllerIps() {
		return controllerIps;
	}
	public static void setControllerIps(List<String> Ips) {
		controllerIps = Ips;
	}
	public static void addCenterController(String ip) {
		controllerIps.add(ip);
	}
	public static int getControllerPort() {
		return controllerPort;
	}
	public static void setControllerPort(int port) {
		controllerPort = port;
	}
	public static String getLocalIp() {
		return localIp;
	}
	public static void setLocalIp(String Ip) {
		localIp = Ip;
	}
	public static int getLocalPort() {
		return localPort;
	}
	public static void setLocalPort(int port) {
		localPort = port;
	}
	public static String getCfgIp() {
		return cfgIp;
	}
	public static void setCfgIp(String Ip) {
		Config.cfgIp = Ip;
	}
	
}
