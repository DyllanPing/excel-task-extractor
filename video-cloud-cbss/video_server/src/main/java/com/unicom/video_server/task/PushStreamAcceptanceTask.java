package com.unicom.video_server.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.dto.PushStreamDeviceInfoDTO;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.enums.DevicePushStatusEnum;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.po.CbssOrderInfoPO;
import com.unicom.video_server.po.CbssRegionPO;
import com.unicom.video_server.po.CbssServiceInfoPO;
import com.unicom.video_server.po.CloudNetworkAiOrderPO;
import com.unicom.video_server.utils.FTPUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.time.DateUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.File;
import java.util.*;

/**
 * @author Zj
 * @Date 2026/1/15 9:25
 */
@Slf4j
@Component
public class PushStreamAcceptanceTask {

	/**
	 * ftp服务器IP
	 */
	@Value("${enterpriseDigital.ftp.host}")
	private String ftpIp;

	@Value("${enterpriseDigital.path}")
	private String path;

	/**
	 * ftp服务器端口
	 */
	@Value("${enterpriseDigital.ftp.port}")
	private Integer ftpPort;

	/**
	 * ftp服务器用户名
	 */
	@Value("${enterpriseDigital.ftp.username}")
	private String ftpUserName;

	/**
	 * ftp服务器密码
	 */
	@Value("${enterpriseDigital.ftp.password}")
	private String ftpPassWord;

	/**
	 * ftp推流表
	 */
	@Value("${enterpriseDigital.ftp.pushStreamUploadPath}")
	private String pushStreamUploadPath;

	/**
	 * ftp受理表
	 */
	@Value("${enterpriseDigital.ftp.acceptanceUploadPath}")
	private String acceptanceUploadPath;

	@Resource
	private DevicePushMappingMapper devicePushMappingMapper;


	@Resource
	private ResourcePackageMapper resourcePackageMapper;

	@Resource
	private CbssServiceInfoMapper cbssServiceInfoMapper;

	@Resource
	private CbssOrderInfoMapper cbssOrderInfoMapper;

	@Resource
	private CbssRegionMapper cbssRegionMapper;

	@Resource
	private CloudNetworkAiOrderMapper cloudNetworkAiOrderMapper;

	@Resource
	private EquipmentCameraMapper videoEquipmentMapper;

	private static final String LIMIT = "LIMIT 1";


	@Scheduled(cron = "${enterpriseDigital.async}")
	@Async("taskSecondExecutor")
	public void enterprisePushStreamAsync() {
		log.info("开始执行企业推流表数据上传");
		try {

			List<String> dataList = new ArrayList<>();

			String statisticDate = DateFormatUtils.format(DateUtils.addDays(new Date(), -1), "yyyyMMdd");

			// 获取前一天的日期范围
			Calendar calendar = Calendar.getInstance();
			calendar.add(Calendar.DAY_OF_MONTH, -1);
			calendar.set(Calendar.HOUR_OF_DAY, 0);
			calendar.set(Calendar.MINUTE, 0);
			calendar.set(Calendar.SECOND, 0);
			Date previousDayStart = calendar.getTime();

			calendar.set(Calendar.HOUR_OF_DAY, 23);
			calendar.set(Calendar.MINUTE, 59);
			calendar.set(Calendar.SECOND, 59);
			Date previousDayEnd = calendar.getTime();

			log.info("查询前一天推送的设备数据，时间范围: {} - {}", previousDayStart, previousDayEnd);

			// 查询前一天推送的设备数据
			List<PushStreamDeviceInfoDTO> deviceInfoList = devicePushMappingMapper.selectPushDeviceInfo(previousDayStart, previousDayEnd, AesEncryptUtil.KEY);

			// 根据设备推送信息查询资源包和用户信息
			deviceInfoList.forEach(deviceInfo -> {
				StringBuilder lineData = new StringBuilder();
				// 市州|区县|许可证号|企业名称|设备编号|频道编号|状态|接入日期|电话号码|登录手机号|套餐类别|套餐金额|系统来源|订单编号

				// 市州名字 - 来自企业的municipal_name
				String municipalName = deviceInfo.getMunicipalName() != null ? deviceInfo.getMunicipalName() : "";
				lineData.append(municipalName).append("|");

				// 区县名字 - 来自企业的county_name
				String countyName = deviceInfo.getCountyName() != null ? deviceInfo.getCountyName() : "";
				lineData.append(countyName).append("|");

				// 许可证号 - 来自mclz_device_push_mapping表的lic_no
				String licNo = deviceInfo.getLicNo() != null ? deviceInfo.getLicNo() : "";
				lineData.append(licNo).append("|");

				// 企业名称 - 来自企业的name
				String enterpriseName = deviceInfo.getEnterpriseName() != null ? deviceInfo.getEnterpriseName() : "";
				lineData.append(enterpriseName).append("|");

				// 设备编号 - platform_device_id作为设备ID
				String platformDeviceId = deviceInfo.getPlatformDeviceId() != null ? deviceInfo.getPlatformDeviceId() : "";
				lineData.append(platformDeviceId).append("|");

				// 频道编号 - platform_channel_id作为通道ID
				String platformChannelId = deviceInfo.getPlatformChannelId() != null ? deviceInfo.getPlatformChannelId() : "";
				lineData.append(platformChannelId).append("|");

				// 状态 - 直接获取push_status
				String pushStatus = deviceInfo.getPushStatus() != null ? deviceInfo.getPushStatus().toString() : "";
				if(pushStatus.equals("1")){
					pushStatus = DevicePushStatusEnum.PUSHED.getCode();
				}else {
					pushStatus = DevicePushStatusEnum.CANCELED.getCode();
				}
				lineData.append(pushStatus).append("|");

				// 接入日期 - push_time，格式为yyyyMMdd
				String pushTime = deviceInfo.getPushTime() != null ? DateFormatUtils.format(deviceInfo.getPushTime(), "yyyyMMdd") : "";
				lineData.append(pushTime).append("|");

				// 电话号码 - 根据resourceId查询user_resource表，判断distribute_type是否为automatic
				String phoneNumber = "";
				String orderId = "";
				String packageType = "";
				String packageAmount = "";

				// 系统来源 - 云网小微为1，CBSS为4
				boolean cloudNetwork = false;

				if (deviceInfo.getResourceId() != null) {
					ResourcePackageEntity resource = resourcePackageMapper.selectById(deviceInfo.getResourceId());

					cloudNetwork = resource != null && "yunwangxiaowei".equals(resource.getDistributeType());

					if (resource != null && resource.getUserIdCbss()!=null) {
						// 只有distribute_type为automatic的数据才有service_id和user_id_cbss信息
						if (resource.getServiceId() != null && resource.getUserIdCbss() != null) {
							// 查询cbss_service_info表获取order_id
							LambdaQueryWrapper<CbssServiceInfoPO> serviceWrapper = new LambdaQueryWrapper<>();
							serviceWrapper.eq(CbssServiceInfoPO::getServiceId, resource.getServiceId())
									.eq(CbssServiceInfoPO::getUserIdCbss, resource.getUserIdCbss())
									.last( LIMIT);

							CbssServiceInfoPO cbssServiceInfo = cbssServiceInfoMapper.selectOne(serviceWrapper);

							if (cbssServiceInfo != null && cbssServiceInfo.getOrderId() != null) {
								// 根据order_id和user_id_cbss查询cbss_order_info表获取serial_number
								LambdaQueryWrapper<CbssOrderInfoPO> orderWrapper = new LambdaQueryWrapper<>();
								orderWrapper.eq(CbssOrderInfoPO::getOrderId, cbssServiceInfo.getOrderId())
										.eq(CbssOrderInfoPO::getUserIdCbss, resource.getUserIdCbss())
										.last( LIMIT);

								CbssOrderInfoPO cbssOrderInfo = cbssOrderInfoMapper.selectOne(orderWrapper);

								if (cbssOrderInfo != null && cbssOrderInfo.getSerialNumber() != null) {
									phoneNumber = cbssOrderInfo.getSerialNumber();
								}

								// 获取订单ID
								orderId = cbssServiceInfo.getOrderId();
							}
							Integer recordDays  = resourcePackageMapper.getRecordDaysById(resource.getId());
							// 套餐类别和金额 - 使用user_resource中的record_days作为云存天数
							if (recordDays != null) {
								// 根据云存天数设置套餐类别和金额
// 根据云存天数设置套餐类别和金额
								if (recordDays == 7) {
									packageType = "7";
									packageAmount = "552";
								} else if (recordDays == 15) {
									packageType = "15";
									packageAmount = "912";
								} else if (recordDays == 30) {
									packageType = "30";
									packageAmount = "1152";
								} else {
									packageType = String.valueOf(recordDays);
									packageAmount = "552";
								}
							}
						}
					}
				}
				// 电话号码 - 从cbss_order_info表的serial_number获取
				lineData.append(phoneNumber).append("|");

				// 登录手机号 - 使用mclz_enterprise中的phone
				String loginPhone = deviceInfo.getEnterprisePhone() != null ? deviceInfo.getEnterprisePhone() : "";
				lineData.append(loginPhone).append("|");

				// 套餐类别
				lineData.append(packageType).append("|");

				// 套餐金额 - 只有distribute_type为automatic的数据才有
				lineData.append(packageAmount).append("|");

				// 系统来源 - 云网小微为1，CBSS为4
				lineData.append(cloudNetwork ? 1 : 4).append("|");

				// 订单编号 - 只有distribute_type为automatic的数据才有
				lineData.append(orderId);

				dataList.add(lineData.toString());
			});

//			if (deviceInfoList.isEmpty()) {
//				log.info("前一天没有推送的设备数据");
//				return;
//			}

			log.info("查询到 {} 条推送设 备数据", deviceInfoList.size());

			// 处理设备数据，这里可以添加具体的业务逻辑
			// 例如：上传到FTP服务器、生成报表等

			String fileName = path + "push_stream_".concat(statisticDate).concat("_01").concat(".txt");

			File file = new File(fileName);
			FileUtils.writeLines(file, "UTF-8", dataList);

			boolean result = FTPUtils.uploadLogFile(ftpIp, ftpUserName, ftpPassWord, ftpPort, pushStreamUploadPath, file.getName(), file);

			if (!result) {
				log.error("企业推流表数据上传失败");
			}
			FileUtils.deleteQuietly(file);
			log.info("企业推流表数据上传生成成功，路径:{}", fileName);

		} catch (Exception e) {
			log.error("执行企业推流表数据上传任务异常", e);
		}
	}

	@Scheduled(cron = "${enterpriseDigital.async}")
	@Async("taskSecondExecutor")
	public void enterpriseAcceptanceAsync() {
		log.info("开始执行企业受理表数据上传");
		try {
			List<String> dataList = new ArrayList<>();

			String statisticDate = DateFormatUtils.format(DateUtils.addDays(new Date(), -1), "yyyyMMdd");

			// 获取前一天的日期范围
			Calendar calendar = Calendar.getInstance();
			calendar.add(Calendar.DAY_OF_MONTH, -1);
			calendar.set(Calendar.HOUR_OF_DAY, 0);
			calendar.set(Calendar.MINUTE, 0);
			calendar.set(Calendar.SECOND, 0);
			Date previousDayStart = calendar.getTime();

			calendar.set(Calendar.HOUR_OF_DAY, 23);
			calendar.set(Calendar.MINUTE, 59);
			calendar.set(Calendar.SECOND, 59);
			Date previousDayEnd = calendar.getTime();

			log.info("查询前一天的企业受理数据，时间范围: {} - {}", previousDayStart, previousDayEnd);
			List<Integer> types = resourcePackageMapper.getTypeByScene();
			// 查询user_resource表，过滤条件：type为cloud，distribute_type为automatic，delete状态为0，create_time为前一天
			LambdaQueryWrapper<ResourcePackageEntity> resourceWrapper = new LambdaQueryWrapper<>();
			resourceWrapper
					.eq(ResourcePackageEntity::getResourceType,1)
					.and(item -> item.ne(ResourcePackageEntity::getDistributeType, "yunwangxiaowei")
							.or().isNull(ResourcePackageEntity::getDistributeType))
					.in(ResourcePackageEntity::getResourceTypeId,types)
					.eq(ResourcePackageEntity::getDeleteStatus, 0)
					.ge(ResourcePackageEntity::getCreateTime, previousDayStart)
					.le(ResourcePackageEntity::getCreateTime, previousDayEnd)
					.isNotNull(ResourcePackageEntity::getServiceId)
					.isNotNull(ResourcePackageEntity::getUserIdCbss);

			List<ResourcePackageEntity> resourceList = resourcePackageMapper.selectList(resourceWrapper);

			log.info("查询到 {} 条符合条件的resource数据", resourceList.size());

			// 根据resource数据生成受理表数据
			resourceList.forEach(resource -> {
				StringBuilder lineData = new StringBuilder();
				// 市州|受理日期|电话号码|登录手机号|路数|套餐类别|套餐金额|系统来源|订单编号|状态|发展人编号|发展人姓名|发展人渠道编码|发展人渠道名称

				// 市州 - 通过user_resource的service_id和user_id_cbss查询cbss_service_info，再查询cbss_order_info获取eparchy_code
				String municipalName = "";
				String phoneNumber = "";
				String loginPhone = "";
				String orderId = "";

				if (resource.getServiceId() != null && resource.getUserIdCbss() != null) {
					// 查询cbss_service_info表
					LambdaQueryWrapper<CbssServiceInfoPO> serviceWrapper = new LambdaQueryWrapper<>();
					serviceWrapper.eq(CbssServiceInfoPO::getServiceId, resource.getServiceId())
							.eq(CbssServiceInfoPO::getUserIdCbss, resource.getUserIdCbss())
							.last(LIMIT);

					CbssServiceInfoPO cbssServiceInfo = cbssServiceInfoMapper.selectOne(serviceWrapper);

					if (cbssServiceInfo != null) {
						// 获取登录手机号
						loginPhone = cbssServiceInfo.getMobileNumber() != null ? cbssServiceInfo.getMobileNumber() : "";

						// 查询cbss_order_info表获取eparchy_code和serial_number
						if (cbssServiceInfo.getOrderId() != null) {
							LambdaQueryWrapper<CbssOrderInfoPO> orderWrapper = new LambdaQueryWrapper<>();
							orderWrapper.eq(CbssOrderInfoPO::getUserIdCbss, resource.getUserIdCbss())
									.eq(CbssOrderInfoPO::getOrderId, cbssServiceInfo.getOrderId())
									.last(LIMIT);

							CbssOrderInfoPO cbssOrderInfo = cbssOrderInfoMapper.selectOne(orderWrapper);

							if (cbssOrderInfo != null) {
								// 获取电话号码
								phoneNumber = cbssOrderInfo.getSerialNumber() != null ? cbssOrderInfo.getSerialNumber() : "";

								// 获取订单编号
								orderId = cbssServiceInfo.getOrderId() != null ? cbssServiceInfo.getOrderId() : "";

								// 获取市州信息
								if (cbssOrderInfo.getEparchyCode() != null) {
									CbssRegionPO cbssRegion = cbssRegionMapper.selectById(cbssOrderInfo.getEparchyCode());
									if (cbssRegion != null && cbssRegion.getName() != null) {
										municipalName = cbssRegion.getName();
									}
								}
							}
						}
					}
				}

				// 市州
				lineData.append(municipalName).append("|");

				// 受理日期 - 使用user_resource的create_time
				String acceptDate = resource.getCreateTime() != null ?
					DateFormatUtils.format(resource.getCreateTime(), "yyyyMMdd") : "";
				lineData.append(acceptDate).append("|");

				// 电话号码 - 使用cbss_order_info中的serial_number
				lineData.append(phoneNumber).append("|");

				// 登录手机号 - 使用cbss_service_info中的mobile_number
				lineData.append(loginPhone).append("|");

				// 路数 - 使用user_resource的num
				String routeCount = resource.getTotalCount() != null ? resource.getTotalCount().toString() : "";
				lineData.append(routeCount).append("|");

				Integer recordDays  = resourcePackageMapper.getRecordDaysById(resource.getId());
				// 套餐类别 - 直接使用record_days
				String packageType = recordDays == null ? "" : recordDays.toString();
				String packageAmount = "";

				if (recordDays != null && resource.getTotalCount() != null) {
					int num = resource.getTotalCount();

					// 套餐金额 = 路数 * 对应套餐类别的金额
					if (recordDays == 7) {
						packageAmount = String.valueOf(num * 552);
					} else if (recordDays == 15) {
						packageAmount = String.valueOf(num * 912);
					} else if (recordDays == 30) {
						packageAmount = String.valueOf(num * 1152);
					} else {
						packageAmount = String.valueOf(num * 552);
					}
				}

				lineData.append(packageType).append("|");
				lineData.append(packageAmount).append("|");

				// 系统来源 - 云网小微为1（见appendCloudNetworkAcceptanceData），CBSS为4
				lineData.append(4).append("|");

				// 订单编号
				lineData.append(orderId).append("|");

				// 状态 - 根据resource_id统计设备推送状态
				lineData.append(calculatePushStatus(resource.getId())).append("|");

				// 发展人编号（暂时留空）
				lineData.append("|");
				// 发展人姓名（暂时留空）
				lineData.append("|");
				// 发展人渠道编码（暂时留空）
				lineData.append("|");
				// 发展人渠道名称（暂时留空）
				lineData.append("");

				dataList.add(lineData.toString());
			});

//			if (resourceList.isEmpty()) {
//				log.info("前一天没有企业受理数据");
//				return;
//			}

			int cloudNetworkCount = appendCloudNetworkAcceptanceData(
					dataList, previousDayStart, previousDayEnd);
			log.info("查询到 {} 条普通企业受理数据，{} 条云网小微企业受理数据",
					resourceList.size(), cloudNetworkCount);

			// 撤单数据：以撤单日期为受理日期，补充一条状态为3（失效）的受理记录
			int cbssRevokeCount = appendCbssRevokeAcceptanceData(
					dataList, previousDayStart, previousDayEnd);
			int cloudNetworkRevokeCount = appendCloudNetworkRevokeAcceptanceData(
					dataList, previousDayStart, previousDayEnd);
			log.info("补充 {} 条普通企业撤单数据，{} 条云网小微撤单数据",
					cbssRevokeCount, cloudNetworkRevokeCount);

			// 生成文件并上传到SFTP服务器
			String fileName = path + "acceptance_".concat(statisticDate).concat("_01").concat(".txt");

			File file = new File(fileName);
			FileUtils.writeLines(file, "UTF-8", dataList);

			boolean result = FTPUtils.uploadLogFile(ftpIp, ftpUserName, ftpPassWord, ftpPort, acceptanceUploadPath, file.getName(), file);

			if (!result) {
				log.error("企业受理表数据上传失败");
			}
			FileUtils.deleteQuietly(file);
			log.info("企业受理表数据上传生成成功，路径:{}", fileName);

		} catch (Exception e) {
			log.error("执行企业受理表数据上传任务异常", e);
		}
	}

	private int appendCloudNetworkAcceptanceData(List<String> dataList, Date startTime, Date endTime) {
		Long lastId = null;
		int count = 0;
		while (true) {
			LambdaQueryWrapper<ResourcePackageEntity> wrapper = new LambdaQueryWrapper<>();
			wrapper.eq(ResourcePackageEntity::getResourceType, 1)
					.eq(ResourcePackageEntity::getDistributeType, "yunwangxiaowei")
					.eq(ResourcePackageEntity::getDeleteStatus, 0)
					.ge(ResourcePackageEntity::getCreateTime, startTime)
					.le(ResourcePackageEntity::getCreateTime, endTime)
					.isNotNull(ResourcePackageEntity::getYunWangOrderId)
					.gt(lastId != null, ResourcePackageEntity::getId, lastId)
					.orderByAsc(ResourcePackageEntity::getId)
					.last("LIMIT 500");
			List<ResourcePackageEntity> resources = resourcePackageMapper.selectList(wrapper);
			if (resources.isEmpty()) {
				break;
			}
			for (ResourcePackageEntity resource : resources) {
				lastId = resource.getId();
				LambdaQueryWrapper<CloudNetworkAiOrderPO> acceptanceWrapper = new LambdaQueryWrapper<>();
				acceptanceWrapper.eq(CloudNetworkAiOrderPO::getMergerOrderId, resource.getYunWangOrderId())
						.last(LIMIT);
				CloudNetworkAiOrderPO acceptance = cloudNetworkAiOrderMapper.selectOne(acceptanceWrapper);
				if (acceptance == null) {
					log.warn("云网小微企业受理数据缺少精确关联，跳过资源, resourceId={}, mergerOrderId={}",
							resource.getId(), resource.getYunWangOrderId());
					continue;
				}
				// 已撤单的订单不再作为普通受理记录上报
				if ("撤单".equals(acceptance.getStatus())) {
					continue;
				}
				Integer recordDays = resourcePackageMapper.getRecordDaysById(resource.getId());
				String packageType = recordDays == null ? "" : recordDays.toString();
				String packageAmount = calculatePackageAmount(recordDays, resource.getTotalCount());
				String acceptDate = resource.getCreateTime() == null ? ""
						: DateFormatUtils.format(resource.getCreateTime(), "yyyyMMdd");
				String routeCount = resource.getTotalCount() == null ? "" : resource.getTotalCount().toString();
				// 市州 - 云网小微受理表存的是地市编码，需转换为市州名称
				String municipalName = value(acceptance.getCity());
				if (!municipalName.isEmpty()) {
					CbssRegionPO cbssRegion = cbssRegionMapper.selectById(municipalName);
					if (cbssRegion != null && cbssRegion.getName() != null) {
						municipalName = cbssRegion.getName();
					}
				}
				String lineData = municipalName + "|" + acceptDate + "|"
						+ value(acceptance.getAccessNumber()) + "|" + value(acceptance.getContactPhone()) + "|"
						+ routeCount + "|" + packageType + "|" + packageAmount + "|1|"
						+ value(acceptance.getOrderId()) + "|" + calculatePushStatus(resource.getId()) + "|"
						+ value(acceptance.getDeveloperCode()) + "|" + value(acceptance.getDeveloperName()) + "|"
						+ value(acceptance.getChannelCode()) + "|" + value(acceptance.getChannelName());
				dataList.add(lineData);
				count++;
			}
			if (resources.size() < 500) {
				break;
			}
		}
		return count;
	}

	/**
	 * 普通CBSS撤单数据：以撤单日期为受理日期，为撤单资源包补一条状态为3（失效）的受理记录
	 * 撤单资源包的delete_status可能已被置为1，此处不按delete_status过滤
	 */
	private int appendCbssRevokeAcceptanceData(List<String> dataList, Date startTime, Date endTime) {
		List<Integer> types = resourcePackageMapper.getTypeByScene();
		if (types == null || types.isEmpty()) {
			return 0;
		}
		LambdaQueryWrapper<CbssOrderInfoPO> orderWrapper = new LambdaQueryWrapper<>();
		orderWrapper.eq(CbssOrderInfoPO::getIsRevoke, "1")
				.and(item -> item.ne(CbssOrderInfoPO::getOrderSource, "2")
						.or().isNull(CbssOrderInfoPO::getOrderSource))
				.ge(CbssOrderInfoPO::getUpdateTime, startTime)
				.le(CbssOrderInfoPO::getUpdateTime, endTime);
		List<CbssOrderInfoPO> revokeOrders = cbssOrderInfoMapper.selectList(orderWrapper);
		if (revokeOrders.isEmpty()) {
			return 0;
		}
		int count = 0;
		for (CbssOrderInfoPO cbssOrderInfo : revokeOrders) {
			if (cbssOrderInfo.getOrderId() == null) {
				continue;
			}
			LambdaQueryWrapper<ResourcePackageEntity> resourceWrapper = new LambdaQueryWrapper<>();
			resourceWrapper.eq(ResourcePackageEntity::getOrderId, cbssOrderInfo.getOrderId())
					.eq(ResourcePackageEntity::getResourceType, 1)
					.and(item -> item.ne(ResourcePackageEntity::getDistributeType, "yunwangxiaowei")
							.or().isNull(ResourcePackageEntity::getDistributeType))
					.in(ResourcePackageEntity::getResourceTypeId, types);
			List<ResourcePackageEntity> resources = resourcePackageMapper.selectList(resourceWrapper);
			if (resources.isEmpty()) {
				continue;
			}
			// 市州 - 通过cbss_order_info的eparchy_code查询cbss_region获取市州名称
			String municipalName = "";
			if (cbssOrderInfo.getEparchyCode() != null) {
				CbssRegionPO cbssRegion = cbssRegionMapper.selectById(cbssOrderInfo.getEparchyCode());
				if (cbssRegion != null && cbssRegion.getName() != null) {
					municipalName = cbssRegion.getName();
				}
			}
			// 受理日期 - 撤单数据使用撤单日期（cbss_order_info的update_time）
			String revokeDate = cbssOrderInfo.getUpdateTime() == null ? ""
					: DateFormatUtils.format(cbssOrderInfo.getUpdateTime(), "yyyyMMdd");
			// 电话号码 - 使用cbss_order_info中的serial_number
			String phoneNumber = value(cbssOrderInfo.getSerialNumber());
			String orderId = cbssOrderInfo.getOrderId();
			for (ResourcePackageEntity resource : resources) {
				// 同日撤单（撤单日期与原受理日期为同一天）不上传撤单记录
				String originAcceptDate = resource.getCreateTime() == null ? ""
						: DateFormatUtils.format(resource.getCreateTime(), "yyyyMMdd");
				if (!revokeDate.isEmpty() && revokeDate.equals(originAcceptDate)) {
					continue;
				}
				// 登录手机号 - 使用cbss_service_info中的mobile_number
				String loginPhone = "";
				if (resource.getServiceId() != null && resource.getUserIdCbss() != null) {
					LambdaQueryWrapper<CbssServiceInfoPO> serviceWrapper = new LambdaQueryWrapper<>();
					serviceWrapper.eq(CbssServiceInfoPO::getServiceId, resource.getServiceId())
							.eq(CbssServiceInfoPO::getUserIdCbss, resource.getUserIdCbss())
							.last(LIMIT);
					CbssServiceInfoPO cbssServiceInfo = cbssServiceInfoMapper.selectOne(serviceWrapper);
					if (cbssServiceInfo != null) {
						loginPhone = value(cbssServiceInfo.getMobileNumber());
					}
				}
				Integer recordDays = resourcePackageMapper.getRecordDaysById(resource.getId());
				String packageType = recordDays == null ? "" : recordDays.toString();
				String packageAmount = calculatePackageAmount(recordDays, resource.getTotalCount());
				String routeCount = resource.getTotalCount() == null ? "" : resource.getTotalCount().toString();
				StringBuilder lineData = new StringBuilder();
				lineData.append(municipalName).append("|")
						.append(revokeDate).append("|")
						.append(phoneNumber).append("|")
						.append(loginPhone).append("|")
						.append(routeCount).append("|")
						.append(packageType).append("|")
						.append(packageAmount).append("|")
						.append(4).append("|")
						.append(orderId).append("|")
						// 撤单记录统一上传状态3（失效）
						.append(DevicePushStatusEnum.FAILURE.getCode()).append("|")
						// 发展人编号/姓名/渠道编码/渠道名称（暂时留空）
						.append("|").append("|").append("|").append("");
				dataList.add(lineData.toString());
				count++;
			}
		}
		return count;
	}

	/**
	 * 云网小微撤单数据：以撤单日期为受理日期，为撤单资源包补一条状态为3（失效）的受理记录
	 */
	private int appendCloudNetworkRevokeAcceptanceData(List<String> dataList, Date startTime, Date endTime) {
		LambdaQueryWrapper<CloudNetworkAiOrderPO> acceptanceWrapper = new LambdaQueryWrapper<>();
		acceptanceWrapper.eq(CloudNetworkAiOrderPO::getStatus, "撤单")
				.ge(CloudNetworkAiOrderPO::getUpdateTime, startTime)
				.le(CloudNetworkAiOrderPO::getUpdateTime, endTime);
		List<CloudNetworkAiOrderPO> acceptances = cloudNetworkAiOrderMapper.selectList(acceptanceWrapper);
		if (acceptances.isEmpty()) {
			return 0;
		}
		int count = 0;
		for (CloudNetworkAiOrderPO acceptance : acceptances) {
			if (acceptance.getMergerOrderId() == null) {
				continue;
			}
			LambdaQueryWrapper<ResourcePackageEntity> resourceWrapper = new LambdaQueryWrapper<>();
			resourceWrapper.eq(ResourcePackageEntity::getResourceType, 1)
					.eq(ResourcePackageEntity::getDistributeType, "yunwangxiaowei")
					.eq(ResourcePackageEntity::getYunWangOrderId, acceptance.getMergerOrderId());
			List<ResourcePackageEntity> resources = resourcePackageMapper.selectList(resourceWrapper);
			if (resources.isEmpty()) {
				continue;
			}
			// 市州 - 云网小微受理表存的是地市编码，需转换为市州名称
			String municipalName = value(acceptance.getCity());
			if (!municipalName.isEmpty()) {
				CbssRegionPO cbssRegion = cbssRegionMapper.selectById(municipalName);
				if (cbssRegion != null && cbssRegion.getName() != null) {
					municipalName = cbssRegion.getName();
				}
			}
			// 受理日期 - 撤单数据使用撤单日期（cloud_network_ai_orders的update_time）
			String revokeDate = acceptance.getUpdateTime() == null ? ""
					: DateFormatUtils.format(acceptance.getUpdateTime(), "yyyyMMdd");
			for (ResourcePackageEntity resource : resources) {
				// 同日撤单（撤单日期与原受理日期为同一天）不上传撤单记录
				String originAcceptDate = resource.getCreateTime() == null ? ""
						: DateFormatUtils.format(resource.getCreateTime(), "yyyyMMdd");
				if (!revokeDate.isEmpty() && revokeDate.equals(originAcceptDate)) {
					continue;
				}
				Integer recordDays = resourcePackageMapper.getRecordDaysById(resource.getId());
				String packageType = recordDays == null ? "" : recordDays.toString();
				String packageAmount = calculatePackageAmount(recordDays, resource.getTotalCount());
				String routeCount = resource.getTotalCount() == null ? "" : resource.getTotalCount().toString();
				String lineData = municipalName + "|" + revokeDate + "|"
						+ value(acceptance.getAccessNumber()) + "|" + value(acceptance.getContactPhone()) + "|"
						+ routeCount + "|" + packageType + "|" + packageAmount + "|1|"
						+ value(acceptance.getOrderId()) + "|"
						// 撤单记录统一上传状态3（失效）
						+ DevicePushStatusEnum.FAILURE.getCode() + "|"
						+ value(acceptance.getDeveloperCode()) + "|" + value(acceptance.getDeveloperName()) + "|"
						+ value(acceptance.getChannelCode()) + "|" + value(acceptance.getChannelName());
				dataList.add(lineData);
				count++;
			}
		}
		return count;
	}

	/**
	 * 根据资源包统计其下设备的推送状态，得到报表状态列
	 * 成功数大于0则为已推流，否则为新受理
	 */
	private String calculatePushStatus(Long resourceId) {
		// 默认状态为1（没有设备被推送）
		String status = DevicePushStatusEnum.NEW_PUSHED.getCode();
		if (resourceId == null) {
			return status;
		}
		// 通过resource_id查询设备推送状态统计
		List<Map<String, Object>> pushStatusList = videoEquipmentMapper.getDevicePushStatusByResourceId(resourceId);
		if (pushStatusList == null || pushStatusList.isEmpty()) {
			return status;
		}
		long successDevices = 0; // 推送成功数量

		// 统计推送成功的设备数量
		for (Map<String, Object> statusMap : pushStatusList) {
			Integer pushStatus = (Integer) statusMap.get("push_status");
			Long deviceCount = (Long) statusMap.get("device_count");

			if (pushStatus == 1) {
				successDevices += deviceCount;
			}
		}

		if (successDevices > 0) {
			status = DevicePushStatusEnum.PUSHED.getCode(); // 部分设备推送成功 或者推送
		}
		return status;
	}

	private String calculatePackageAmount(Integer recordDays, Integer totalCount) {
		if (recordDays == null || totalCount == null) {
			return "";
		}
		int unitPrice = recordDays == 15 ? 912 : recordDays == 30 ? 1152 : 552;
		return String.valueOf(totalCount * unitPrice);
	}

	private String value(String value) {
		return value == null ? "" : value;
	}

}
