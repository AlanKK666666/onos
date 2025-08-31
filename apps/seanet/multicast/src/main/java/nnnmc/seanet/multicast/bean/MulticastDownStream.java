package nnnmc.seanet.multicast.bean;

import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import org.onlab.packet.Ip6Address;

import java.util.Date;
import java.util.Objects;

public class MulticastDownStream {
    public enum Type {
        DIRECT,
        INDIRECT
    }

    private Type type = Type.DIRECT;
    private MulticastNode downStreamNode;
    private Ip6Address localIp;
    private volatile MulticastState.DownStreamState downStreamState;
    private Date timeout;
    private int seqNum;

    private MulticastDownStream() {
        this.timeout = new Date();
        this.localIp = Ip6Address.ZERO;
    }

    public static MulticastDownStream valueOf(MulticastNode downStreamNode) {
        return valueOf(downStreamNode, MulticastState.DownStreamState.IDLE);
    }

    public static MulticastDownStream valueOf(MulticastNode downStreamNode,
                                              MulticastState.DownStreamState downStreamState) {
        Objects.requireNonNull(downStreamNode);
        if (Objects.isNull(downStreamState)) {
            downStreamState = MulticastState.DownStreamState.IDLE;
        }
        return new MulticastDownStream()
                .setDownStreamNode(downStreamNode)
                .setDownStreamState(downStreamState);
    }

    public static MulticastDownStream valueOf(Ip6Address ip6Address, MulticastState.DownStreamState downStreamState) {
        return new MulticastDownStream()
                .setDownStreamNode(MulticastNode.valueOf(ip6Address))
                .setDownStreamState(downStreamState);
    }

    public static MulticastDownStream valueOf(int port, MulticastState.DownStreamState downStreamState) {
        return new MulticastDownStream()
                .setDownStreamNode(MulticastNode.valueOf(port))
                .setDownStreamState(downStreamState);
    }

    public boolean isTimeout() {
        return timeout.getTime() + AppConfig.getHeartbeatTimeout() <= System.currentTimeMillis();
    }

    public boolean isPort() {
        if (Objects.isNull(downStreamNode)) {
            return false;
        }
        return downStreamNode.isPort();
    }

    public boolean isIP() {
        if (Objects.isNull(downStreamNode)) {
            return false;
        }
        return downStreamNode.isIP();
    }

    public MulticastNode getDownStreamNode() {
        return downStreamNode;
    }

    public MulticastDownStream setDownStreamNode(MulticastNode downStreamNode) {
        this.downStreamNode = downStreamNode;
        return this;
    }

    public Ip6Address getLocalIp() {
        return localIp;
    }

    public MulticastDownStream setLocalIp(Ip6Address localIp) {
        if (Objects.nonNull(localIp)) {
            this.localIp = localIp;
        }
        return this;
    }

    public MulticastState.DownStreamState getDownStreamState() {
        if (downStreamState == null) {
            return MulticastState.DownStreamState.NULL;
        }
        return downStreamState;
    }

    public MulticastDownStream setDownStreamState(MulticastState.DownStreamState downStreamState) {
        this.downStreamState = downStreamState;
        return this;
    }

    public Date getTimeout() {
        return timeout;
    }

    public MulticastDownStream setTimeout(Date timeout) {
        this.timeout = timeout;
        return this;
    }

    public Type getType() {
        return type;
    }

    public MulticastDownStream setType(Type type) {
        this.type = type;
        return this;
    }

    public int getSeqNum() {
        return seqNum;
    }

    public MulticastDownStream setSeqNum(int seqNum) {
        this.seqNum = seqNum;
        return this;
    }

    @Override
    public String toString() {
        return "{" + "downStreamNode=" + downStreamNode +
                ", localIp=" + localIp +
                ", downStreamState=" + downStreamState +
                ", updateTime=" + timeout +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MulticastDownStream that = (MulticastDownStream) o;
        return Objects.equals(downStreamNode, that.downStreamNode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(downStreamNode);
    }
}
