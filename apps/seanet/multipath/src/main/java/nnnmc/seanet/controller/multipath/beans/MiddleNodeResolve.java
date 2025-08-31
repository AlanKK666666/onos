package nnnmc.seanet.controller.multipath.beans;

import java.util.Objects;

/**
 * 任意源PE与目的PE间路径中间节点各级解析IP和端口
 *
 * @author fany
 * @since 2024/06/11
 **/
public class MiddleNodeResolve {
    private String sourceDstPe;
    private String seaepLevel1Na;
    private String seaepLevel1Port;

    public MiddleNodeResolve() {
    }

    public MiddleNodeResolve(String sourceDstPe, String seaepLevel1Na, String seaepLevel1Port) {
        this.sourceDstPe = sourceDstPe;
        this.seaepLevel1Na = seaepLevel1Na;
        this.seaepLevel1Port = seaepLevel1Port;
    }

    public String getSourceDstPe() {
        return sourceDstPe;
    }

    public void setSourceDstPe(String sourceDstPe) {
        this.sourceDstPe = sourceDstPe;
    }

    public String getSeaepLevel1Na() {
        return seaepLevel1Na;
    }

    public void setSeaepLevel1Na(String seaepLevel1Na) {
        this.seaepLevel1Na = seaepLevel1Na;
    }

    public String getSeaepLevel1Port() {
        return seaepLevel1Port;
    }

    public void setSeaepLevel1Port(String seaepLevel1Port) {
        this.seaepLevel1Port = seaepLevel1Port;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MiddleNodeResolve that = (MiddleNodeResolve) o;
        return sourceDstPe.equals(that.sourceDstPe)
                && seaepLevel1Na.equals(that.seaepLevel1Na)
                && seaepLevel1Port.equals(that.seaepLevel1Port);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sourceDstPe, seaepLevel1Na, seaepLevel1Port);
    }
}
