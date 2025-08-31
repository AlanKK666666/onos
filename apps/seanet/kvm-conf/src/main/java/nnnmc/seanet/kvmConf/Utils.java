package nnnmc.seanet.kvmConf;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.util.Random;

import nnnmc.seanet.controller.util.CheckDevice;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.NetworkConfigService;
import org.onosproject.net.config.SubjectFactory;
import org.onosproject.net.device.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.base.Charsets;

public class Utils {
	
	private static final Logger log = LoggerFactory.getLogger(Utils.class);
	
	public static String getVmName(int index) {
    	return Const.VM_NAME_PREFIX + (index+2);
    }
	
	public static String getMac4Kvm(int macType, int vmNum, int portNum) {
        Random random = new Random();
        //52:54:00为kvm的mac前缀
        String[] mac = new String[6];
        mac[0] = String.format("%02x", 0x52);
        mac[1] = String.format("%02x", 0x54);
		mac[2] = String.format("%02x", 0x00);
        //预留52:54:00:ff:ff:55给管理网络mac
		if(macType == 1) {
			mac[3] = String.format("%02x", 0xff);
			mac[4] = String.format("%02x", 0xff);
			mac[5] = String.format("%02x", 0x55);
        } else if(macType == 2) {
        	//预留52:54:00:ff:fe给虚拟机管理口mac
			mac[3] = String.format("%02x", 0xff);
			mac[4] = String.format("%02x", 0xfe);
			mac[5] = String.format("%02x", (vmNum+2));
        } else if(macType == 3) {
        	//预留52:54:00:fe给虚拟机桥接网口
        	mac[3] = String.format("%02x", 0xfe);
        	mac[4] = String.format("%02x", (vmNum+2));
        	mac[5] = String.format("%02x", portNum);
        } else {
			mac[3] = String.format("%02x", random.nextInt(0xff));
			mac[4] = String.format("%02x", random.nextInt(0xff));
			mac[5] = String.format("%02x", random.nextInt(0xff));
        }
        return String.join(Const.SEPARATOR_OF_MAC, mac);
    }
    
	public static String getBridgeName(int vmNum, int portNum) {
    	return Const.BRIDGE_NAME_PREFIX + getTunnelKey(vmNum, portNum);
    }
    
	public static String getVxlanName(int vmNum, int portNum) {
    	return Const.VXLAN_NAME_PREFIX + getTunnelKey(vmNum, portNum);
    }
    
	public static int getTunnelKey(int vmNum, int portNum) {
    	return (vmNum+1)*100 + portNum;
    }
	
    public static String getManagementIp(int index) {
    	return Const.VM_IP_PREFIX + (index+2);
    }
	
	public static DeviceId getOvsdDeviceId() {
		return DeviceId.deviceId("ovsdb:" + Const.OVSDB_IP);
	}
	
    public static String getVMVolName(int index) {
    	return getVmName(index) + ".img";
    }
    
    public static String getSlot(int portNum) {
    	return "0x" + String.format("%02x", (portNum+0x10));
    }
    
    public static void copyByFileChannel(File srcFile,File desFile) {
	    FileChannel srcChannel = null;
	    FileChannel desChannel = null;
	    FileInputStream fileInputStream = null;
	    FileOutputStream fileOutputStream = null;
		try {
			fileInputStream = new FileInputStream(srcFile);
			srcChannel = fileInputStream.getChannel();
			fileOutputStream = new FileOutputStream(desFile); 
			desChannel = fileOutputStream.getChannel();
			desChannel.transferFrom(srcChannel, 0, srcChannel.size());
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if(srcChannel != null) {
				try {
					srcChannel.close();
				} catch (IOException e) {
					e.printStackTrace();
				}	
			}
		    if(desChannel != null) {
		    	try {
					desChannel.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
		    }
		    if(fileInputStream != null) {
		    	try {
					fileInputStream.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
		    }
		    if(fileOutputStream != null) {
		    	try {
					fileOutputStream.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
		    }
		}
	}
	
	public static boolean uploadFile(String urlStr, String fileName, String fileStr) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;
		try {
			httpclient = HttpClients.createDefault();
			HttpPost httppost = new HttpPost(urlStr);
			ContentType strContent = ContentType.create("text/plain",Charsets.UTF_8);
			HttpEntity reqEntity = MultipartEntityBuilder.create()
					.addBinaryBody("file", fileStr.getBytes(), strContent, fileName)
					.build();
			
			httppost.setEntity(reqEntity);
			response = httpclient.execute(httppost);
            HttpEntity resEntity = response.getEntity();
            EntityUtils.consume(resEntity);
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		} finally {
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		return true;
	}
	
	public static int getIdByDeviceIdForPof(String deviceId) {
		int id = 0;
		try {
			id = Integer.valueOf(deviceId.split(":")[1], 16);
        	id = id%256;
    	} catch (Exception e) {
    		log.error(e.getMessage(), e);
    	}
    	return id;
	}

	public static int getIdByDeviceIdForP4(Device device) {
		int id = 0;
		try {
			id = Integer.valueOf(device.annotations().value("managementAddress").split("=")[1]);
			id = id%256;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
		return id;
	}
	
	public static String getOSPFv2RouterId(Device device) {
		if(CheckDevice.checkPof(device.id())){
			return Const.POF_ROUTER_ID + getIdByDeviceIdForPof(device.id().toString());
		}else if(CheckDevice.checkP4(device.id())){
			return Const.P4_ROUTER_ID + getIdByDeviceIdForP4(device);
		}
		return null;
	}
	
	public static String getOSPFv3RouterId(Device device) {
		if(CheckDevice.checkPof(device.id())){
			return Const.POF_ROUTER_ID + getIdByDeviceIdForPof(device.id().toString());
		}else if(CheckDevice.checkP4(device.id())){
			return Const.P4_ROUTER_ID + getIdByDeviceIdForP4(device);
		}
		return null;
	}
	
	public static String getISISRouterId(Device device) {
		if(CheckDevice.checkPof(device.id())){
			return Const.POF_ROUTER_ID + getIdByDeviceIdForPof(device.id().toString());
		}else if(CheckDevice.checkP4(device.id())){
			return Const.P4_ROUTER_ID + getIdByDeviceIdForP4(device);
		}
		return null;
	}
}
