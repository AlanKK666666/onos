package org.onosproject.net;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <pre>
 *  省份枚举定义，参考工信部省份缩写
 *  <a href=https://www.miit.gov.cn/zwgk/zcwj/wjfb/gg/art/2020/art_e6ae132e19d541348f930d1dd6654f3d.html>工信部区域划分</a>
 *  <a href=https://www.nmpa.gov.cn/wwwroot/otc02228/gya022285.htm>行政区划代码</a>
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.2.0.0
 **/
public enum Province {
    /**
     * 未知省份
     */
    UNKNOWN(-1, "unknown"),
    /**
     * 北京市
     */
    BJ(11, "BJ"),
    /**
     * 天津市
     */
    TJ(12, "TJ"),
    /**
     * 河北省
     */
    HE(13, "HE"),
    /**
     * 山西省
     */
    SX(14, "SX"),
    /**
     * 内蒙古自治区
     */
    NM(15, "NM"),
    /**
     * 辽宁省
     */
    LN(21, "LN"),
    /**
     * 吉林省
     */
    JL(22, "JL"),
    /**
     * 黑龙江省
     */
    HL(23, "HL"),
    /**
     * 上海市
     */
    SH(31, "SH"),
    /**
     * 江苏省
     */
    JS(32, "JS"),
    /**
     * 浙江省
     */
    ZJ(33, "ZJ"),
    /**
     * 安徽省
     */
    AH(34, "AH"),
    /**
     * 福建省
     */
    FJ(35, "FJ"),
    /**
     * 江西省
     */
    JX(36, "JX"),
    /**
     * 山东省
     */
    SD(37, "SD"),
    /**
     * 河南省
     */
    HA(41, "HA"),
    /**
     * 湖北省
     */
    HB(42, "HB"),
    /**
     * 湖南省
     */
    HN(43, "HN"),
    /**
     * 广东省
     */
    GD(44, "GD"),
    /**
     * 广西壮族自治区
     */
    GX(45,"GX"),
    /**
     * 海南省
     */
    HI(46, "HI"),
    /**
     * 重庆市
     */
    CQ(50, "CQ"),
    /**
     * 四川省
     */
    SC(51, "SC"),
    /**
     * 贵州省
     */
    GZ(52, "GZ"),
    /**
     * 云南省
     */
    YN(53, "YN"),
    /**
     * 西藏自治区
     */
    XZ(54, "XZ"),
    /**
     * 陕西省
     */
    SN(61, "SN"),
    /**
     * 甘肃省
     */
    GS(62, "GS"),
    /**
     * 青海省
     */
    QH(63, "QH"),
    /**
     * 宁夏回族自治区
     */
    NX(64, "NX"),
    /**
     * 新疆维吾尔族自治区
     */
    XJ(65, "XJ"),
    /**
     * 台湾省
     */
    TW(71, "TW"),
    /**
     * 香港
     */
    HK(81, "HK"),
    /**
     * 澳门
     */
    MO(82, "MO")
    ;

    Province(int code, String name) {
        this.name = name;
        this.code = code;
    }

    /**
     * 根据code进行缓存，组播查询频繁，避免每次for循环
     */
    private static final Map<Integer, Province> CACHE_CODE = new ConcurrentHashMap<>();

    static {
        for (Province province : values()) {
            CACHE_CODE.put(province.code, province);
        }
    }
    /**
     * 省份编码
     */
    private int code;
    /**
     * 省份名称
     */
    private String name;

    /**
     * 根据省份编码获取省份枚举
     *
     * @param code  省份编码
     * @return  省份枚举类型
     */
    public static Province getProvinceByCode(int code) {
        Province province = CACHE_CODE.get(code);
        if (Objects.isNull(province)) {
            return UNKNOWN;
        }
        return province;
    }

    /**
     * 根据省份拼音获取省份类型枚举
     *
     * @param name  省份拼音
     * @return  省份类型枚举
     */
    public static Province getProvinceByName(String name) {
        for(Province province : values()) {
            if (province.name().equalsIgnoreCase(name)) {
                return province;
            }
        }
        return UNKNOWN;
    }

    /**
     * 获取省份编码
     *
     * @return  省份编码
     */
    public int provinceCode() {
        return this.code;
    }

    /**
     * 获取省份名称（拼音）
     *
     * @return  省份名称的拼音
     */
    public String provinceName() {
        return this.name;
    }

}
