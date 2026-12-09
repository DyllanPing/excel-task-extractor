package com.unicom.role_right_shiro.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.vo.AdminUserVO;
import com.unicom.role_right_shiro.vo.MeiTuanSecretVO;
import com.unicom.role_right_shiro.vo.SecretVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author yangpeng
 * @version 创建时间：2020年7月30日 下午12:22:18
 * 类说明:
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    UserEntity getById(Long id);

    int updatePassword(UserEntity user);

    UserEntity getByUsername(String username);

    String getAppUrl();

    List<String> getKeys();

    SecretVO getHmacSecret(String appKey);

    MeiTuanSecretVO getMeituanSecret(String id);

    Map<String,Object> getNewVersion();

    Integer hasResource(String username);

    Integer isOnlyYunwangResource(@Param("userId") Long userId);

    UserEntity getUserByUserIdCbss(String userIdCbss);

    Long getCountByCreator(Long userId);

    IPage<AdminUserVO> pageAdminUser(Page<AdminUserVO> page,
                                      @Param("regionIds") List<String> regionIds,
                                      @Param("username") String username,
                                      @Param("realName") String realName,
                                      @Param("aesKey") String aesKey,
                                      @Param("userType") String userType);

    /**
     * 根据 type_code 获取字典映射列表，每项包含 dict_key 和 dict_value
     */
    List<Map<String, String>> getDictByTypeCode(@Param("typeCode") String typeCode);
}
