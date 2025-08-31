package nnnmc.seanet.multicast.service.chain;

/**
 * @author : heyishuai
 * @since : 2024/7/15 16:55
 */
public interface NodeFilter<T, R> {
    enum TerminalType {
        WRR,
        RANDOM,
    }

    R filter(Chain<T, R> chain);
}
