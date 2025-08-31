package nnnmc.seanet.tempflowrule.bean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/3/27 14:52
 * Pop2PeConfig
 * <br>
 * eg:<em>pof0000003###192.168.3.7###2###192.168.8.3###9988,pof0000004###192.168.3.8###3###192.168.8.4###9989</em>
 */
public class Pop2PeConfig {
    private static Logger logger = LoggerFactory.getLogger(Pop2PeConfig.class);
    private String uri;
    private String srcIp;
    private Integer inPort;
    private String dstIp;

    public static List<Pop2PeConfig> intoList(String pop2Pe) {
        List<Pop2PeConfig> pop2PeConfigs = new ArrayList<>();
        String[] configArray = pop2Pe.trim().split(",");
        for (String config : configArray) {
            String[] configValues = config.split("###");

            Pop2PeConfig pop2PeConfig = new Pop2PeConfig();
            pop2PeConfig.setUri(configValues[0]);
            pop2PeConfig.setSrcIp(configValues[1]);
            pop2PeConfig.setInPort(Integer.valueOf(configValues[2]));
            pop2PeConfig.setDstIp(configValues[3]);

            pop2PeConfigs.add(pop2PeConfig);
        }
        logger.info("[intoList] pop2Pe:{} pop2PeConfigs:{}", pop2Pe, pop2PeConfigs.toArray());
        return pop2PeConfigs;
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getSrcIp() {
        return srcIp;
    }

    public void setSrcIp(String srcIp) {
        this.srcIp = srcIp;
    }

    public Integer getInPort() {
        return inPort;
    }

    public void setInPort(Integer inPort) {
        this.inPort = inPort;
    }

    public String getDstIp() {
        return dstIp;
    }

    public void setDstIp(String dstIp) {
        this.dstIp = dstIp;
    }

    @Override
    public String toString() {
        return "Pop2PeConfig{" +
                "uri='" + uri + '\'' +
                ", srcIp='" + srcIp + '\'' +
                ", inPort=" + inPort +
                ", dstIp='" + dstIp + '\'' +
                '}';
    }
}
