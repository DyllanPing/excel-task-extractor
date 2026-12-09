package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.InspectionRecordSubmitDTO;
import com.unicom.video_server.service.InspectionSubmissionService;
import org.springframework.validation.annotation.Validated;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.InspectionRecordVO;
import com.unicom.video_server.vo.InspectionTemplateVO;
import com.unicom.video_server.vo.StoreVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@Api(tags = "远程巡店")
@RestController
@RequestMapping("/inspection/remote")
public class RemoteInspectionController {

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private InspectionSubmissionService submissionService;

    @GetMapping("/stores")
    @Operation(summary = "可巡店门店列表")
    public ResponseResult<List<StoreVO>> stores() {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        List<StoreEntity> stores = storeMapper.selectList(
                new LambdaQueryWrapper<StoreEntity>()
                        .eq(StoreEntity::getEnterpriseId, enterpriseId)
                        .orderByAsc(StoreEntity::getName));
        List<StoreVO> vos = stores.stream().map(s -> {
            StoreVO vo = new StoreVO();
            vo.setId(s.getId());
            vo.setName(s.getName());
            vo.setFullAddress(s.getFullAddress());
            vo.setCity(s.getCity());
            vo.setLetter(getFirstLetter(s.getName()));
            return vo;
        }).collect(Collectors.toList());
        return ResponseResult.success(vos);
    }

    @GetMapping("/template")
    @Operation(summary = "获取摄像头关联模板")
    public ResponseResult<InspectionTemplateVO> template(@RequestParam Long storeId, @RequestParam Long equipmentId) {
        return ResponseResult.success(submissionService.template(storeId, equipmentId));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交巡店记录")
    public ResponseResult<InspectionRecordVO> submit(@Validated @RequestBody InspectionRecordSubmitDTO dto) {
        return ResponseResult.success(submissionService.submit(dto, "remote"));
    }

    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = new HanyuPinyinOutputFormat();
    static {
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
    }

    private static String getFirstLetter(String name) {
        if (name == null || name.isEmpty()) {
            return "";
        }
        try {
            String[] pinyin = PinyinHelper.toHanyuPinyinStringArray(name.charAt(0), PINYIN_FORMAT);
            if (pinyin != null && pinyin.length > 0) {
                return pinyin[0].substring(0, 1).toUpperCase();
            }
        } catch (BadHanyuPinyinOutputFormatCombination ignored) {
        }
        return String.valueOf(name.charAt(0)).toUpperCase();
    }
}
