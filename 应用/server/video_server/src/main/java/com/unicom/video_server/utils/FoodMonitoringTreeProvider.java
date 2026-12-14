package com.unicom.video_server.utils;

import com.unicom.video_server.dto.LabelValueDTO;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FoodMonitoringTreeProvider {
    private static List<LabelValueDTO> monitoringTreeCache;

    @PostConstruct
    public void initMonitoringTreeCache() {
        // 普通食品生产
        LabelValueDTO normalFoodProduce = new LabelValueDTO("普通食品生产", "normalFoodProduce", null);

        // 特殊食品生产
        LabelValueDTO specialFoodProduce = new LabelValueDTO("特殊食品生产", "specialFoodProduce", null);

        // 普通食品销售
        LabelValueDTO normalFoodSell = new LabelValueDTO("普通食品销售", "normalFoodSell", null);

        // 特殊食品销售
        LabelValueDTO specialFoodSell = new LabelValueDTO("特殊食品销售", "specialFoodSell", null);

        // 餐饮服务
        LabelValueDTO foodDrinkService = new LabelValueDTO("餐饮服务", "foodDrinkService", null);

        // 创建子节点
        // 普通食品生产的子节点
        // 原辅料仓库,成品库,原料验收配料投料,生产过程控制,灌装/包装,库房
        LabelValueDTO rawMaterialWarehouse = new LabelValueDTO("原辅料仓库", "01", null);
        LabelValueDTO finishedProductWarehouse = new LabelValueDTO("成品库", "02", null);
        LabelValueDTO rawMaterialAcceptance = new LabelValueDTO("原料验收", "03", null);
        LabelValueDTO IngredientsFeeding = new LabelValueDTO("配料投料", "04", null);
        LabelValueDTO productionProcessControl = new LabelValueDTO("生产过程控制", "05", null);
        LabelValueDTO fillingPackaging = new LabelValueDTO("灌装/包装", "06", null);
        LabelValueDTO storageRoom = new LabelValueDTO("库房", "07", null);
        normalFoodProduce.setChildren(Arrays.asList(
                rawMaterialWarehouse, finishedProductWarehouse, rawMaterialAcceptance, IngredientsFeeding,
                productionProcessControl, fillingPackaging, storageRoom
        ));

        // 特殊食品生产的子节点
        // 收乳，原辅料验收、贮存人员洗手消毒，进料脱包，配料、称量，投料混合，喷雾干燥和冷却降温(湿法工艺)，内包，半成品、成品储存，出厂检验，原辅料存储，洗手消毒，进料(投料)，制粒、压片、灌装、混合、内包装、灭菌消毒等生产工艺中的其他关键工序，半成品或成品库贮存，实验室品控环检验环节
        LabelValueDTO milkCollection = new LabelValueDTO("收乳", "20", null);
        LabelValueDTO rawMaterialAcceptanceDisinfection = new LabelValueDTO("原辅料验收、贮存", "21", null);
        LabelValueDTO personnelHandWashDisinfects = new LabelValueDTO("人员洗手消毒", "22", null);
        LabelValueDTO feedingUnpacking = new LabelValueDTO("进料脱包", "23", null);
        LabelValueDTO mixingWeighing = new LabelValueDTO("配料、称量", "24", null);
        LabelValueDTO feedingMixing = new LabelValueDTO("投料混合", "25", null);
        LabelValueDTO sprayDrying = new LabelValueDTO("喷雾干燥和冷却降温(湿法工艺)", "26", null);
        LabelValueDTO innerPackaging = new LabelValueDTO("内包", "27", null);
        LabelValueDTO semiFinishedStorage = new LabelValueDTO("半成品、成品储存", "28", null);
        LabelValueDTO factoryInspection = new LabelValueDTO("出厂检验", "29", null);
        LabelValueDTO rawMaterialStorage = new LabelValueDTO("原辅料存储", "30", null);
        LabelValueDTO handWashingDisinfection = new LabelValueDTO("洗手消毒", "31", null);
        LabelValueDTO feeding = new LabelValueDTO("进料(投料)", "32", null);
        LabelValueDTO granulationTabletFilling = new LabelValueDTO("制粒、压片、灌装、混合、内包装、灭菌消毒等关键工序", "33", null);
        LabelValueDTO finishedProductStorage = new LabelValueDTO("半成品或成品库贮存", "34", null);
        LabelValueDTO labQualityControl = new LabelValueDTO("实验室品控环检验环节", "35", null);
        specialFoodProduce.setChildren(Arrays.asList(
                milkCollection, rawMaterialAcceptanceDisinfection, personnelHandWashDisinfects, feedingUnpacking,
                mixingWeighing, feedingMixing, sprayDrying, innerPackaging,
                semiFinishedStorage, factoryInspection, rawMaterialStorage,
                handWashingDisinfection, feeding, granulationTabletFilling,
                finishedProductStorage, labQualityControl
        ));

        // 普通食品销售的子节点
        LabelValueDTO sellingArea = new LabelValueDTO("售卖区域", "50", null);
        normalFoodSell.setChildren(Collections.singletonList(sellingArea));

        // 特殊食品销售的子节点
        LabelValueDTO specialFoodCabinet = new LabelValueDTO("特殊食品销售专柜", "60", null);
        specialFoodSell.setChildren(Collections.singletonList(specialFoodCabinet));

        // 餐饮服务的子节点
        // 贮存，初加工，加工烹饪，专间，专用操作区，分装供餐，餐饮具清洗消毒，餐厨废弃物处理
        LabelValueDTO storageCatering = new LabelValueDTO("贮存", "70", null);
        LabelValueDTO preliminaryProcessing = new LabelValueDTO("初加工", "71", null);
        LabelValueDTO cooking = new LabelValueDTO("加工烹饪", "72", null);
        LabelValueDTO specialRoom = new LabelValueDTO("专间", "73", null);
        LabelValueDTO specialOperationArea = new LabelValueDTO("专用操作区", "74", null);
        LabelValueDTO mealDistribution = new LabelValueDTO("分装供餐", "75", null);
        LabelValueDTO utensilCleaning = new LabelValueDTO("餐饮具清洗消毒", "76", null);
        LabelValueDTO wasteDisposal = new LabelValueDTO("餐厨废弃物处理", "77", null);
        foodDrinkService.setChildren(Arrays.asList(
                storageCatering, preliminaryProcessing, cooking, specialRoom,
                specialOperationArea, mealDistribution, utensilCleaning,
                wasteDisposal
        ));

        // 构建根节点列表并缓存
        monitoringTreeCache = Arrays.asList(
                normalFoodProduce,
                specialFoodProduce,
                normalFoodSell,
                specialFoodSell,
                foodDrinkService
        );
    }

    public List<LabelValueDTO> getMonitoringTreeCache() {
        return monitoringTreeCache;
    }

    public List<LabelValueDTO> getMonitoringTree(String entCategoryAllLevel, String entClassify) {
        List<LabelValueDTO> monitoringTree = getMonitoringTreeCache();
        if (StringUtils.isEmpty(entCategoryAllLevel) || StringUtils.isEmpty(entClassify)) {
            return Collections.emptyList();
        }
        // 处理各种主体业态编码
        switch (entClassify) {
            // 普通食品生产、湘小作坊 (01,03 >> 01-07)
            case "01":
            case "03":
                monitoringTree = monitoringTree.stream()
                        .filter(labelValueDTO -> "普通食品生产".equals(labelValueDTO.getLabel()))
                        .collect(Collectors.toList());
                break;
            // 特殊食品生产 (09 >> 20-35)
            case "09":
                monitoringTree = monitoringTree.stream()
                        .filter(labelValueDTO -> "特殊食品生产".equals(labelValueDTO.getLabel()))
                        .collect(Collectors.toList());
                break;
            // 餐饮服务、单位食堂、湘小餐饮 (06,10,04 >> 70-77)
            case "06":
            case "10":
            case "04":
                monitoringTree = monitoringTree.stream()
                        .filter(labelValueDTO -> "餐饮服务".equals(labelValueDTO.getLabel()))
                        .collect(Collectors.toList());
                break;
            // 其他食品经营者、预包装、食用农产品集中交易市场、湘小食品店 (05,07,08,11 >> 50)
            case "05":
            case "07":
            case "08":
            case "11":
                // 这些类型都对应售卖区域(50)，创建新的监控树节点
                LabelValueDTO sellingArea = new LabelValueDTO("售卖区域", "50", null);
                LabelValueDTO otherFoodSeller = new LabelValueDTO("其他食品经营者", "otherFoodSeller",
                        Collections.singletonList(sellingArea));
                monitoringTree = Collections.singletonList(otherFoodSeller);
                break;
            // 普通食品流通、特殊食品流通 (02 >> 根据业态明细判断)
            case "02":
                switch (entCategoryAllLevel) {
                    case "02001": // 普通食品流通 (02 >> 50)
                        monitoringTree = monitoringTree.stream()
                                .filter(labelValueDTO -> "普通食品销售".equals(labelValueDTO.getLabel()))
                                .collect(Collectors.toList());
                        break;
                    case "02002": // 特殊食品流通 (02 >> 60)
                        monitoringTree = monitoringTree.stream()
                                .filter(labelValueDTO -> "特殊食品销售".equals(labelValueDTO.getLabel()))
                                .collect(Collectors.toList());
                        break;
                    case "02003": // 特殊食品流通和普通食品流通 (02 >> 50, 60)
                        monitoringTree = monitoringTree.stream()
                                .filter(labelValueDTO -> "特殊食品销售".equals(labelValueDTO.getLabel()) || "普通食品销售".equals(labelValueDTO.getLabel()))
                                .collect(Collectors.toList());
                        break;
                    default:
                        // 如果业态明细不匹配，返回空列表
                        return Collections.emptyList();
                }
                break;
            default:
                // 不支持的主体业态编码，返回空列表
                return Collections.emptyList();
        }
        return monitoringTree;
    }
}
