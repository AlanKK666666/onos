package nnnmc.seanet.controller.multipath.beans;

import org.onlab.packet.Ip6Address;

import java.util.Objects;

public class SeaIdNa {
    private SeaId seaId;
    private Ip6Address ip6Address;

    private SeaIdNa(){
    }

    public static SeaIdNa valueOf(SeaId seaId, Ip6Address ip6Address) {
        Objects.requireNonNull(seaId);
        Objects.requireNonNull(ip6Address);
        SeaIdNa seaIdInfoKey = new SeaIdNa();
        return seaIdInfoKey.setNa(ip6Address).setSeaId(seaId);
    }

    public Ip6Address getNa() {
        return ip6Address;
    }

    public SeaId getSeaId() {
        return seaId;
    }

    public SeaIdNa setNa(Ip6Address ip6Address) {
        this.ip6Address = ip6Address;
        return this;
    }

    public SeaIdNa setSeaId(SeaId seaId) {
        this.seaId = seaId;
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SeaIdNa that = (SeaIdNa) o;
        return Objects.equals(ip6Address, that.ip6Address) && Objects.equals(seaId, that.seaId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ip6Address, seaId);
    }

    @Override
    public String toString() {
        return "seaId=" + seaId +
                ", ip6Address=" + ip6Address;
    }
}
