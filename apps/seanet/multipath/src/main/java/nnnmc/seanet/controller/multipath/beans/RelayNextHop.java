package nnnmc.seanet.controller.multipath.beans;

import org.onlab.packet.Ip6Address;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * @author fany
 * @since 2024/06/05
 **/
public class RelayNextHop {

    private Ip6Address extAddr;
    private SeaId auxSeaId;
    private int mIra;
    private int emi;
    private List<List<Ip6Address>> nextHop;

    public RelayNextHop() {
    }

    public RelayNextHop(Ip6Address extAddr, SeaId auxSeaId, int mIra, int emi) {
        this.extAddr = extAddr;
        this.auxSeaId = auxSeaId;
        this.mIra = mIra;
        this.emi = emi;
    }

    public RelayNextHop(Ip6Address extAddr, SeaId auxSeaId, int mIra, int emi, List<List<Ip6Address>> nextHop) {
        this.extAddr = extAddr;
        this.auxSeaId = auxSeaId;
        this.mIra = mIra;
        this.emi = emi;
        this.nextHop = new ArrayList<>();
        for(List<Ip6Address> path : nextHop){
            this.nextHop.add(path);
        }
    }

    public Ip6Address getExtAddr() {
        return extAddr;
    }

    public void setExtAddr(Ip6Address extAddr) {
        this.extAddr = extAddr;
    }

    public SeaId getAuxSeaId() {
        return auxSeaId;
    }

    public void setAuxSeaId(SeaId auxSeaId) {
        this.auxSeaId = auxSeaId;
    }

    public int getmIra() {
        return mIra;
    }

    public void setmIra(int mIra) {
        this.mIra = mIra;
    }

    public int getEmi() {
        return emi;
    }

    public void setEmi(int emi) {
        this.emi = emi;
    }

    public List<List<Ip6Address>> getNextHop() {
        return nextHop;
    }

    public void setNextHop(List<List<Ip6Address>> nextHop) {
        List<List<Ip6Address>> newNextHop = new ArrayList<>();
        for(List<Ip6Address> path : nextHop){
            newNextHop.add(path);
        }
        this.nextHop = newNextHop;
    }

    public boolean equalsNoNextHop(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RelayNextHop that = (RelayNextHop) o;
        return mIra == that.mIra && emi == that.emi
                && Objects.equals(auxSeaId, that.auxSeaId) && Objects.equals(extAddr, that.extAddr);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RelayNextHop that = (RelayNextHop) o;
        return mIra == that.mIra && emi == that.emi
                && Objects.equals(auxSeaId, that.auxSeaId) && Objects.equals(nextHop, that.nextHop)&& Objects.equals(extAddr, that.extAddr);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extAddr, auxSeaId, mIra, emi, nextHop);
    }

    @Override
    public String toString() {
        return new StringJoiner(", ", "relay next hop info [", "]")
                .add("extAddr=" + extAddr)
                .add("auxSeaId=" + auxSeaId)
                .add("mIra=" + mIra)
                .add("emi=" + emi)
                .add("nextHop=" + nextHop)
                .toString();
    }
}
