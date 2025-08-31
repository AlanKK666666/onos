package org.onosproject.net.flow;

import org.onosproject.net.flow.oldbatch.FlowRuleBatchEvent;
import org.onosproject.store.StoreDelegate;

/**
 * <pre>
 *  Flow rule cache delegate abstraction.
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/10
 * @since SeaCentralCtl 1.4.0
 **/
public interface FlowRuleCacheDelegate extends StoreDelegate<FlowRuleBatchEvent> {
}
