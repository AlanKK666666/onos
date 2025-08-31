package nnnmc.seanet.controller.init.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

import java.util.ArrayList;
import java.util.Iterator;
/**
 * 表状态的抽象类，定义表状态的基本方法
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public abstract class TableState {


    private FlowRule currentFlowRule;//当前下发FlowRule

    private boolean end;//state是否结束

    private ArrayList<FlowRuleBuilder> entries = new ArrayList<FlowRuleBuilder>();//流表构造函数列表

    public Iterator<FlowRuleBuilder> it;//流表构造函数迭代器

    /**
     * 定义flowrule构造函数的函数类接口，抽象各表所需的flowrule构造方法
     */
    @FunctionalInterface
    public interface FlowRuleBuilder {
        FlowRule buildEntry(DeviceId deviceId, ApplicationId appId);
    }
    /**
     * 表状态构造函数
     */
    public TableState(){};

    /**
     * 获取当前状态下一条下发的flowrule
     *
     * @param deviceId 设备id
     * @param appId 应用id
     * @return 该设备当前表状态下需要下发的下一条flowrule。无下一条FlowRule时，返回null
     */
    public FlowRule nextFlowRule(DeviceId deviceId, ApplicationId appId){
        if(it.hasNext()){
            setCurrentFlowRule(it.next().buildEntry(deviceId, appId));
            return getCurrentFlowRule();
        }else{
            setCurrentFlowRule(null);
            return null;
        }
    };

    /**
     * 获取下一个表状态
     *
     * @return 下一个表状态
     */
    abstract TableState getNextState();

    /**
     * 获取当前下发的flowrule
     *
     * @return 当前下发的flowRule
     */
    public FlowRule getCurrentFlowRule(){
        return this.currentFlowRule;
    }

    /**
     * 检查当前状态是否结束
     *
     * @return 当前状态结束返回true否则返回false
     */
    public boolean isEnd(){
        return this.end;
    }

    /**
     * 结束当前状态
     */
    public void end(){
        this.end = true;
    }

    /**
     * 设置当前下发flowRule
     *
     * @param currentFlowRule 需要设置的flowRule
     */
    public void setCurrentFlowRule(FlowRule currentFlowRule) {
        this.currentFlowRule = currentFlowRule;
    }

    /**
     * 添加flowRule构造方法到该状态
     *
     * @param flowRuleBuilder flowRule构造方法
     */
    public void addFlowRuleBuilder(FlowRuleBuilder flowRuleBuilder){
        entries.add(flowRuleBuilder);
    }

    /**
     * 获取本状态的flowRule构造方法迭代器
     *
     * @return flowRule构造方法迭代器
     */
    public Iterator<FlowRuleBuilder> initIterator() {
        return it = entries.iterator();
    }

    /**
     * 检查本状态是否还有需要下发的flowRule
     *
     * @return 存在未下发flowRule返回true，否则false
     */
    public boolean hasNextFlowRule(){
        return it.hasNext();
    }

    /**
     * 比较当前下发的flowRule与指定flowRule是否相等
     *
     * @param flowRule 指定FlowRule
     * @return 相等返回true，否则false
     */
    public boolean checkCurrentFlowRule(FlowRule flowRule){
        if(currentFlowRule == null){
            return false;
        }
        return currentFlowRule.equals(flowRule);
    }
}
