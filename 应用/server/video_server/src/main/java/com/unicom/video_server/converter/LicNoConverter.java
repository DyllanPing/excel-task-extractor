package com.unicom.video_server.converter;

import com.unicom.video_server.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;
import org.mapstruct.Named;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 许可证与相关实体之间的转换器
 * 使用MapStruct自动生成转换代码
 */
@Mapper(componentModel = "spring")
public interface LicNoConverter {

	@Named("getCurrentTimestamp")
	default String getCurrentTimestamp() {
		return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
	}

	@Mapping(source = "entCategoryAlllevel", target = "entCategoryAllLevel")
	LicNoUnisCIDRespDTO convertCID(LicenseItem succNo);

	List<LicNoUnisCIDRespDTO> convertCIDList(List<LicenseItem> succNos);

//	LicenseCreditCodeCheckDTO convert(User user);

	@Mappings({
		@Mapping(target = "timestamp", expression = "java(getCurrentTimestamp())")
	})
	FoodLicAddUpdateReq convert(LicenseItem item);

	default List<FoodLicAddUpdateReq> convertList(List<LicenseItem> succNo, Map<String, String> licNoOwnerMap, Map<String, String> licNoPhoneMap) {
		List<FoodLicAddUpdateReq> foodLicAddUpdateReqs = new ArrayList<>();
		for (LicenseItem item : succNo) {
			FoodLicAddUpdateReq foodLicAddUpdateReq = convert(item);
			foodLicAddUpdateReq.setEtpsPerson(licNoOwnerMap.get(item.getLicNo()));
			foodLicAddUpdateReq.setEtpsTel(licNoPhoneMap.get(item.getLicNo()));
			foodLicAddUpdateReqs.add(foodLicAddUpdateReq);
		}
		return foodLicAddUpdateReqs;
	}

//	@Mappings({
//		@Mapping(target = "unisCID", source = "socialCode"),
//		@Mapping(target = "licNo", source = "licNo"),
//	})
//	FoodLicDeleteReq convertDeleteReq(Enterprise enterprise);
//
//    List<FoodLicDeleteReq> convertDeleteReqs(List<Enterprise> enterpriseList);

}
