package nnnmc.seanet.stealth.api;

import nnnmc.seanet.stealth.db.StealthDao;
import org.onlab.packet.IpAddress;

import java.util.List;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public interface StealthDaoService {
    /**
     *  通过seaId查询信息
     * @param seaId 隐匿id
     * @return StealthDao 数据对象
     */
   StealthDao query(String seaId);

    /**
     *  查询所有的对象
     * @return 返回所有的对象列表
     */
    List<StealthDao> queryAll();

    /**
     * 插入一个对象
     * @param dao 插入一个对象
     */
   void insert(StealthDao dao);

    /**
     * 通过seaId删除对象
     * @param seaId 隐匿id
     */
    void delete(String seaId);

    /**
     *  删除id中对应的一个ip
     * @param seaId 隐匿id
     * @param ip ip
     */
    void delete(String seaId, IpAddress ip);

    /**
     * 更新
     * @param dao 更新一个对象
     */
    void update(StealthDao dao);
}
