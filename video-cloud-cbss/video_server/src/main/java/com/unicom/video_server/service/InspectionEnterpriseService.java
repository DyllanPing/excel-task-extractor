package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.InspectionScoreUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;

/** CBSS 新建/补建企业的最小原子操作，不对历史企业批量补模板。 */
@Service
public class InspectionEnterpriseService {
    @Resource private EnterpriseMapper enterpriseMapper;
    @Resource private UserInspectionRoleMapper roleMapper;
    @Resource private InspectionTemplateMapper templateMapper;
    @Resource private InspectionCategoryMapper categoryMapper;
    @Resource private InspectionItemMapper itemMapper;

    @Transactional(rollbackFor = Exception.class)
    public void initialize(Long userId, String enterpriseName) {
        // 对已有账号锁行，即使企业尚不存在也能串行化多实例初始化。
        if (enterpriseMapper.lockUser(userId) == null) throw new ServiceException("企业账号不存在");
        if (enterpriseMapper.selectById(userId) != null) return;
        EnterpriseEntity enterprise = new EnterpriseEntity();
        enterprise.setId(userId);
        enterprise.setName(enterpriseName);
        enterprise.setAdminUserId(userId);
        enterprise.setStatus(1);
        enterpriseMapper.insert(enterprise);
        UserInspectionRoleEntity role = new UserInspectionRoleEntity();
        role.setUserId(userId);
        role.setEnterpriseId(userId);
        role.setInspectionRole("admin");
        roleMapper.insert(role);
        InspectionTemplateEntity template = new InspectionTemplateEntity();
        template.setEnterpriseId(userId);
        template.setName("默认模板");
        template.setIndustry("通用零售");
        template.setIsCurrent(1);
        template.setIsDefault(1);
        template.setScoreVersion(1);
        templateMapper.insert(template);
        for (int i = 0; i < CATEGORY_NAMES.length; i++) {
            InspectionCategoryEntity category = new InspectionCategoryEntity();
            category.setTemplateId(template.getId());
            category.setName(CATEGORY_NAMES[i]);
            category.setSortOrder(i);
            category.setTotalScore(25);
            categoryMapper.insert(category);
            for (int j = 0; j < ITEMS[i].length; j++) {
                InspectionItemEntity item = new InspectionItemEntity();
                item.setCategoryId(category.getId());
                item.setName(ITEMS[i][j][0]);
                item.setStandard(ITEMS[i][j][1]);
                item.setSortOrder(j);
                item.setScore(InspectionScoreUtils.share(25, ITEMS[i].length, j));
                itemMapper.insert(item);
            }
        }
    }

    private static final String[] CATEGORY_NAMES = {"环境卫生", "店铺环境", "服务接待", "安全管理"};
    // 来源：v2.2.0 已确认默认模板；分值由算法生成，源表的余数位置不沿用。
    private static final String[][][] ITEMS = {
        {
            {"门头灯箱干净无灰尘", "门头灯箱干净无灰尘，门头灯按时开启关闭（8:00-17:00关闭状态）"},
            {"地面整洁无垃圾", "地面无污渍、无杂物、无积水"},
            {"垃圾篓无溢出", "垃圾篓内垃圾不超过2/3，周围地面无垃圾"},
            {"货架无灰尘", "货架表面、商品表面无明显灰尘"},
            {"门口整洁度", "门口无杂物、无污渍、无积水"},
            {"店内照明正常", "所有照明灯正常开启，无损坏"},
            {"温度舒适度", "空调温度适宜（夏季24-26℃，冬季18-22℃）"},
            {"通风良好无异味", "店内空气清新，无异味"}
        },
        {
            {"货架整齐度", "货架商品摆放整齐，正面朝外，丰满度达标"},
            {"价格标签完整", "所有商品均有价格标签，标签清晰无破损"},
            {"促销物料规范", "活动海报张贴规范整齐符合公司张贴标准，要求无污染、无褪色、无破损"},
            {"收银台整齐规范", "收银台整齐规范摆放，不得随意张贴小纸条及非公司下发的物料，收银台下方线路整齐"}
        },
        {
            {"营业员形象要求", "头发标准：不染夸张颜色，不留奇异发型，不披头散发；着装标准：穿配应季工服，不穿拖鞋上班；站姿标准：站立有序，不手插口袋，不双手抱胸，不倚靠货架"},
            {"服务用语规范", "顾客进离店必须使用服务用语：欢迎语、目光友善、语调适中；欢迎语：欢迎光临XXXX"},
            {"员工仪容仪表", "员工着装整洁，佩戴工牌，精神面貌良好"},
            {"服务态度", "主动问候顾客，耐心解答问题，无冷漠/不耐烦行为"}
        },
        {
            {"消防通道畅通", "消防通道无堵塞，消防标识清晰可见"},
            {"监控设备正常", "店内监控设备正常运行，画面清晰"},
            {"用电安全", "电线无裸露、无乱拉乱接，配电箱关闭"},
            {"灭火器检查", "灭火器在有效期内，压力正常，摆放位置正确"}
        }
    };
}
