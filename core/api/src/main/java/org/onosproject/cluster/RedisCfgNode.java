package org.onosproject.cluster;

import org.onlab.packet.IpAddress;

/**
 * @author puhaiyang
 * RedisCfgNode
 */
public class RedisCfgNode {
    private IpAddress ip;
    private Integer port;
    private String password;

    public RedisCfgNode() {
    }

    public RedisCfgNode(IpAddress ip, Integer port, String password) {
        this.ip = ip;
        this.port = port;
        this.password = password;
    }

    public IpAddress getIp() {
        return ip;
    }

    public void setIp(IpAddress ip) {
        this.ip = ip;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
