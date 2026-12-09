package com.unicom.role_right_shiro.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.dto.AdminUserAddDTO;
import com.unicom.role_right_shiro.dto.AdminUserEditDTO;
import com.unicom.role_right_shiro.dto.UserAddDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.vo.AdminUserVO;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * @author yangpeng
 * @version 创建时间：2020年7月30日 下午12:22:18
 * 类说明:
 */
public interface UserService extends IService<UserEntity> {

    void updatePassword(String username, String password);

    void updatePhone(String newPhone);

    /**
     * 当前登录用户是否为云网小微用户（名下有效资源包全部为云网小微类型）
     */
    boolean isYunwangxiaoweiUser();

    UserEntity getByUsername(String username);

    UserEntity addUser(UserAddDTO userAddDTO,String orderTime);

    UserEntity addUser(UserAddDTO userAddDTO, String orderTime, boolean sendOpenAccountMessage);

    //是否有有效的资源包
    boolean hasResource(String username);

    UserEntity getUserByUserIdCbss(String userIdCbss);

    Set<String> createUser(List<String> userName);

    void updateLogin(Long userId, Date loginTime,String type);

    Long getCountByCreator();

    IPage<AdminUserVO> pageAdminUser(Integer pageNum, Integer pageSize, List<String> regionIds, String username, String realName, String aesKey, String userType);

    void addAdminUser(AdminUserAddDTO dto);

    void updateAdminUser(AdminUserEditDTO dto);

    void deleteAdminUser(Long id);

    void resetPassword(Long id);
}
