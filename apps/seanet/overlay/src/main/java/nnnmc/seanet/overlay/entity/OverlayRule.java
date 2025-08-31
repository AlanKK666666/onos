package nnnmc.seanet.overlay.entity;

import nnnmc.seanet.overlay.Constants;
import org.onosproject.net.flow.FlowRule;

import java.sql.Time;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/1/10
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayRule {
    private FlowRule rule;
    private long respTimeLimit;

    public OverlayRule(FlowRule rule){
        this.rule = rule;
        this.respTimeLimit = System.currentTimeMillis() + Constants.FLOWRULE_TIMEOUT;
    }
    @Override
    public int hashCode() {
        return rule.hashCode();
    }
    @Override
    public boolean equals(Object o){
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OverlayRule that = (OverlayRule) o;

        if (!rule.equals(that.rule)) {
            return false;
        }
        return true;
    }

    public long getRespTimeLimit(){
        return this.respTimeLimit;
    }

    public FlowRule getRule(){
        return this.rule;
    }
}
