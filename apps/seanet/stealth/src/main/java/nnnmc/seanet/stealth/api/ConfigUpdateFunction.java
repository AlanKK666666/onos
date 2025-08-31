package nnnmc.seanet.stealth.api;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @data 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@FunctionalInterface
public interface ConfigUpdateFunction {
    /**
     *  下一跳值更新
     * @param intv
     */
    void nextNodeUpdateIntvUpdate(Integer intv);
}
