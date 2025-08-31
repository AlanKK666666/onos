package nnnmc.seanet.multicast.service.chain;

/**
 * 责任链接口
 *
 * @author : heyishuai
 * @since : 2024/7/15 15:36
 */
public interface Chain<T, R> {
    /**
     * 处理的参数
     */
    T param();

    /**
     * 处理
     * @param param 请求参数
     * @return 处理结果
     */
    R process(T param);
}
