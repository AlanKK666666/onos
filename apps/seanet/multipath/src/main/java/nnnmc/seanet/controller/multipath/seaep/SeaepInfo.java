package nnnmc.seanet.controller.multipath.seaep;

import org.onlab.packet.IpAddress;

import java.util.Objects;

public class SeaepInfo {
    private IpAddress ip;
    private int port;

    public SeaepInfo(IpAddress ip, int port) {
        this.ip = ip;
        this.port = port;
    }

    public void setIp(IpAddress ip) {
        this.ip = ip;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public IpAddress getIp() {
        return this.ip;
    }

    public int getPort() {
        return this.port;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SeaepInfo seaepInfo = (SeaepInfo) o;
        return port == seaepInfo.port && Objects.equals(ip, seaepInfo.ip);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ip, port);
    }
}
