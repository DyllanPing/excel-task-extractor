package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.GroupInfoListDTO;
import com.unicom.video_server.dto.GroupWithDevicesDTO;
import com.unicom.video_server.entity.GroupInfoEntity;
import com.unicom.video_server.vo.PageDeviceVO;

import java.util.List;

public interface GroupInfoService extends IService<GroupInfoEntity> {

    Boolean validateDuplicateGroupName(String groupName,UserInfo user);

    Boolean validateGroupCountLimit(UserInfo user);

    Page<GroupInfoListDTO> listUser(UserInfo user, String name, Integer pageNum, Integer pageSize);

    List<GroupInfoListDTO> listUserApp(UserInfo user, String name);

    List<GroupWithDevicesDTO> getGroupsWithDevices(Long userId);

    List<PageDeviceVO> listUserDevices(Long userId);

    void deleteGroup(Integer id);
    GroupInfoListDTO getGroupInfoApp(Integer id, Long userId);
}
