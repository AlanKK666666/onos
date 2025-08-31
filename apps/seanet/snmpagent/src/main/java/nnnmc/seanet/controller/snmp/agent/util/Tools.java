package nnnmc.seanet.controller.snmp.agent.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;

import org.snmp4j.agent.mo.snmp.NotificationOriginatorImpl;
import org.snmp4j.log.LogAdapter;
import org.snmp4j.log.LogFactory;

public class Tools{
	
	private static final LogAdapter logger = LogFactory.getLogger(NotificationOriginatorImpl.class);


	public static int getFreeDiskSpace() {
		
		File disPartition = new File("/");
		long diskFreeSpace = disPartition.getUsableSpace()/1024/1024;
		
		return (int)diskFreeSpace;
	}

	public static int getTotalDiskSpace() {
		File disPartition = new File("/");
		long diskTotalSpace = disPartition.getTotalSpace()/1024/1024;
		
		return (int)diskTotalSpace;
	}


	public static int getUsedMem() {
		String os = (String) System.getProperty("os.name");
		if ((os != null) && (os.toLowerCase().startsWith("win"))) {
			return 0;
		}
		int memUsed = 0;
		int memFree = 0;
		int memTotal = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/meminfo");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 0; i < ar.length; i++) {
				String[] br = ar[i].split("\\s+");
				if (br[0].equals("MemTotal:")) {
					memTotal = (Integer.parseInt(br[1])/1000);
				} else if (br[0].equals("MemFree:")) {
					memFree = Integer.parseInt(br[1])/1000;
				} else {
				}
			}
			memUsed = memTotal - memFree;
			return memUsed;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getFreeMem() {
		String os = (String) System.getProperty("os.name");
		if ((os != null) && (os.toLowerCase().startsWith("win"))) {
			return 0;
		}
		int memFree = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/meminfo");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 0; i < ar.length; i++) {
				String[] br = ar[i].split("\\s+");
				if (br[0].equals("MemFree:")) {
					memFree = Integer.parseInt(br[1])/1000;
					break;
				}
			}
			return memFree;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getTotalMem() {
		String os = (String) System.getProperty("os.name");
		if ((os != null) && (os.toLowerCase().startsWith("win"))) {
			return 0;
		}
		return getFreeMem() + getUsedMem();
	}

	public static int getMemUsage() {
		String os = (String) System.getProperty("os.name");
		if ((os != null) && (os.toLowerCase().startsWith("win"))) {
			return 0;
		}
		int memFree = 0;
		int memTotal = 0;
		int memUsage = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/meminfo");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 0; i < ar.length; i++) {
				String[] br = ar[i].split("\\s+");
				if (br[0].equals("MemTotal:")) {
					memTotal = Integer.parseInt(br[1])/1000;
				} else if (br[0].equals("MemFree:")) {
					memFree = Integer.parseInt(br[1])/1000;
				} else {

				}
			}
			memUsage = (int) Math.round(100.0 * (double) (memTotal - memFree) / (double) memTotal);
			return memUsage;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}

	}

	public static int getCpuUsage() {
		String os = (String) System.getProperty("os.name");
		if ((os != null) && (os.toLowerCase().startsWith("win"))) {
			return 0;
		}
		int cpuUsage = 0;
		int cpuIdle = 0;
		int cpuTotal = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/stat");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}

			if (in != null) {
				in.close();
			}

			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 0; i < ar.length; i++) {
				String[] br = ar[i].split("\\s+");
				if (br[0].equals("cpu")) {
					cpuIdle = Integer.parseInt(br[4])/1000;
					for (int j = 1; j < br.length; j++) {
						cpuTotal += Integer.parseInt(br[j])/1000;
					}
					cpuUsage = (int) Math.round(100.0 - 100.0 * (double) cpuIdle / (double) cpuTotal);
					break;
				}
			}
			return cpuUsage;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getCpuIdle() {
		String os = (String) System.getProperty("os.name");
		if ((os != null) && (os.toLowerCase().startsWith("win"))) {
			return 0;
		}

		int cpuUsage = 0;
		int cpuIdle = 0;
		int cpuTotal = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/stat");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 0; i < ar.length; i++) {
				String[] br = ar[i].split("\\s+");
				if (br[0].equals("cpu")) {
					cpuIdle = Integer.parseInt(br[4])/1000;
					for (int j = 1; j < br.length; j++) {
						cpuTotal += Integer.parseInt(br[j])/1000;
					}
					cpuUsage = (int) Math.round(100.0 * (double) cpuIdle / (double) cpuTotal);
					break;
				}
			}
			return cpuUsage;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getTransmitPackets() {
		int transmitPackets = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/net/dev");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 2; i < ar.length; i++) {
				String[] br = ar[i].split("\\:");
				br[1] = br[1].trim();
				String[] cr = br[1].split("\\s+");
				transmitPackets += Integer.parseInt(cr[9])/1000;
			}
			return transmitPackets;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getTransmitErrorPackets() {
		int transmitErrPackets = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/net/dev");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 2; i < ar.length; i++) {
				String[] br = ar[i].split("\\:");
				br[1] = br[1].trim();
				String[] cr = br[1].split("\\s+");
				transmitErrPackets += (Integer.parseInt(cr[10])/1000);
			}
			return transmitErrPackets;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getTransmitDropPackets() {
		int transmitDropPackets = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/net/dev");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 2; i < ar.length; i++) {
				String[] br = ar[i].split("\\:");
				br[1] = br[1].trim();
				String[] cr = br[1].split("\\s+");
				transmitDropPackets += (Integer.parseInt(cr[11])/1000);
			}
			return transmitDropPackets;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getReceivePackets() {
		int revPackets = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/net/dev");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 2; i < ar.length; i++) {
				String[] br = ar[i].split("\\:");
				br[1] = br[1].trim();
				String[] cr = br[1].split("\\s+");
				revPackets += (Integer.parseInt(cr[1])/1000);
			}
			return revPackets;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getReceiveErrorPackets() {
		int revErrPackets = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/net/dev");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 2; i < ar.length; i++) {
				String[] br = ar[i].split("\\:");
				br[1] = br[1].trim();
				String[] cr = br[1].split("\\s+");
				revErrPackets += (Integer.parseInt(cr[2])/1000);
			}
			return revErrPackets;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}

	public static int getReceiveDropPackets() {
		int revDropPackets = 0;
		InputStream in = null;
		StringBuffer sb = new StringBuffer();
		try {
			in = new FileInputStream("/proc/net/dev");
			int c;
			while ((c = in.read()) != -1) {
				sb.append((char) c);
			}
			if (in != null) {
				in.close();
			}
			String result = sb.toString();
			String[] ar = result.split("\\n");
			for (int i = 2; i < ar.length; i++) {
				String[] br = ar[i].split("\\:");
				br[1] = br[1].trim();
				String[] cr = br[1].split("\\s+");
				revDropPackets += (Integer.parseInt(cr[2])/1000);
			}
			return revDropPackets;
		} catch (Exception e) {
			try {
				if (in != null) {
					in.close();
				}
			} catch (IOException ex) {
				logger.error(e.getMessage(), e);
			}
			return -1;
		}
	}
	
	
	public static String getPercent(double data, int digit) {
		NumberFormat numberFormat = NumberFormat.getPercentInstance();
		numberFormat.setMinimumFractionDigits(digit);
		return numberFormat.format(data);
	}
	
	
	
	// 功能：Linux CPU使用信息
	public static Map<?, ?> cpuInfo() {
		InputStreamReader inputs = null;
		BufferedReader buffer = null;
		Map<String, Object> map = new HashMap<String, Object>();
		try {
			inputs = new InputStreamReader(new FileInputStream("/proc/stat"));
			buffer = new BufferedReader(inputs);
			String line = "";
			while (true) {
				line = buffer.readLine();
				if (line == null) {
					break;
				}
				if (line.startsWith("cpu")) {
					StringTokenizer tokenizer = new StringTokenizer(line);
					List<String> temp = new ArrayList<String>();
					while (tokenizer.hasMoreElements()) {
						String value = tokenizer.nextToken();
						temp.add(value);
					}
					map.put("user", temp.get(1));
					map.put("nice", temp.get(2));
					map.put("system", temp.get(3));
					map.put("idle", temp.get(4));
					map.put("iowait", temp.get(5));
					map.put("irq", temp.get(6));
					map.put("softirq", temp.get(7));
					map.put("total", String.valueOf(Double.parseDouble((String)temp.get(1))+Double.parseDouble((String)temp.get(2))+Double.parseDouble((String)temp.get(3))+
							Double.parseDouble((String)temp.get(4))+Double.parseDouble((String)temp.get(5))+Double.parseDouble((String)temp.get(6))
							+Double.parseDouble((String)temp.get(7))));
					break;
				}
			}
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		} finally {
			try {
				buffer.close();
				inputs.close();
			} catch (Exception e2) {
				logger.error(e2.getMessage(), e2);
			}
		}
		return map;
	}
	
	
	@SuppressWarnings("unchecked")
	public static int getCpuIdleInfo() {
		Map<String, Object> map = new HashMap<String, Object>();
		double cpuIdle = -1;
		try {
			map = (Map<String, Object>) cpuInfo();
			String cpuIdleInfo = (String) map.get("idle");
			String cpuTotalInfo = (String) map.get("total");
			cpuIdle = (Double.parseDouble(cpuIdleInfo)/Double.parseDouble(cpuTotalInfo))*100;
		}catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		return (int)cpuIdle;
	}

	@SuppressWarnings("unchecked")
	public static int getCpuUserInfo() {
		
		Map<String, Object> map = new HashMap<String, Object>();
		double cpuUser = 0;
		try {
			map = (Map<String, Object>) cpuInfo();
			String cpuUserInfo = (String) map.get("user");
			String cpuTotalInfo = (String) map.get("total");
			cpuUser = (Double.parseDouble(cpuUserInfo)/Double.parseDouble(cpuTotalInfo))*100;
		}catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		return (int)cpuUser;
	}

	@SuppressWarnings("unchecked")
	public static int getCpuSystemInfo() {
		
		Map<String, Object> map = new HashMap<String, Object>();
		double cpuSystem = -1;
		try {
			map = (Map<String, Object>) cpuInfo();
			String cpuSystemInfo = (String) map.get("system");
			String cpuTotalInfo = (String) map.get("total");
			cpuSystem = (Double.parseDouble(cpuSystemInfo)/Double.parseDouble(cpuTotalInfo))*100;
		}catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		
		return (int)cpuSystem;
	}
	
}