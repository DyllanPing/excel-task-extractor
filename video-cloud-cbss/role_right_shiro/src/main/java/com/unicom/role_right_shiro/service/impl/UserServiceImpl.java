package com.unicom.role_right_shiro.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.uuid.Generators;
import com.unicom.common.IConstants;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.dto.AdminUserAddDTO;
import com.unicom.role_right_shiro.dto.AdminUserEditDTO;
import com.unicom.role_right_shiro.dto.UserAddDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.AdminUserVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.DataUtil;
import com.unicom.utils.MessageUtils;
import com.unicom.utils.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.crypto.hash.SimpleHash;
import org.apache.shiro.util.ByteSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@Transactional
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, UserEntity> implements UserService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private MessageUtils messageUtils;

    @Override
    public void updatePassword(String username, String password) {
        UserEntity user = userMapper.getByUsername(username);
        int count = 500;
        String hashAlgorithmName = "SHA-1";
        UUID uuid = Generators.randomBasedGenerator().generate();
        // 加密盐值
        ByteSource newSalt = ByteSource.Util.bytes(uuid.toString());
        user.setPassword(new SimpleHash(hashAlgorithmName, password, newSalt, count).toString());
        user.setSalt(uuid.toString());
        this.userMapper.updatePassword(user);

    }

    @Override
    public void updatePhone(String newPhone) {
        Long userId = SessionUserUtils.getUser().getId();
        UserEntity currentUser = userMapper.selectById(userId);
        if (currentUser == null) {
            throw new ServiceException(IConstants.USER_NOT_EXIST);
        }
        // 仅持有云网小微资源包（名下资源包全部为云网小微类型）的用户支持修改手机号
        Integer count = userMapper.isOnlyYunwangResource(userId);
        if (count == null || count <= 0) {
            throw new ServiceException("仅云网小微用户支持修改手机号");
        }
        String encryptedPhone = AesEncryptUtil.aesEncrypt(newPhone);
        if (encryptedPhone.equals(currentUser.getUsername())) {
            throw new ServiceException("新手机号不能与当前手机号相同");
        }
        // 新手机号唯一性校验
        if (getByUsername(encryptedPhone) != null) {
            throw new ServiceException("该手机号已被注册");
        }
        UserEntity user = new UserEntity();
        user.setId(userId);
        user.setUsername(encryptedPhone);
        user.setUpdateTime(new Date());
        userMapper.updateById(user);
    }

    @Override
    public boolean isYunwangxiaoweiUser() {
        Long userId = SessionUserUtils.getUser().getId();
        Integer count = userMapper.isOnlyYunwangResource(userId);
        return count != null && count > 0;
    }

    @Override
    public UserEntity getByUsername(String username) {
        return userMapper.getByUsername(username);
    }

    @Override
    public UserEntity addUser(UserAddDTO userAddDTO,String orderTime) {
        return addUser(userAddDTO, orderTime, true);
    }

    @Override
    public UserEntity addUser(UserAddDTO userAddDTO, String orderTime, boolean sendOpenAccountMessage) {
        String phoneNumber = userAddDTO.getUsername();
        //校验是否为空
        if (StringUtils.isEmpty(phoneNumber)) {
            throw new ServiceException(IConstants.NULL_PARAM);
        }
        phoneNumber = AesEncryptUtil.aesEncrypt(phoneNumber);
        UserEntity userEntityExist = getByUsername(phoneNumber);
        //校验号码
        if (userEntityExist != null) {
            log.error("用户已存在：{}", phoneNumber);
            return userEntityExist;
        }
        UserEntity userEntity = new UserEntity();
        userEntity.setUsername(phoneNumber);
        userEntity.setRegionId(userAddDTO.getRegionCode());
        userMapper.insert(userEntity);
//        if (sendOpenAccountMessage) {
//            messageUtils.sendOpenAccountMessage(AesEncryptUtil.aesDecrypt(userEntity.getUsername()), orderTime);
//        }
        return userEntity;
    }

    @Override
    public boolean hasResource(String username) {
        return userMapper.hasResource(username) > 0;
    }

    @Override
    public UserEntity getUserByUserIdCbss(String userIdCbss) {
        return userMapper.getUserByUserIdCbss(userIdCbss);
    }

    @Override
    public Set<String> createUser(List<String> userNames) {
        List<String> encryptedUserNames = new ArrayList<>();
        for (String userName : userNames) {
            encryptedUserNames.add(AesEncryptUtil.aesEncrypt(userName)); // 假设无需密钥参数
        }
        UserInfo user = SessionUserUtils.getUser();
        String regionId = user.getRegionId();
        List<String> createIds = new ArrayList<>();
        LambdaQueryWrapper<UserEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(UserEntity::getUsername,encryptedUserNames).eq(UserEntity::isDeleteStatus,0);
        List<UserEntity> list = userMapper.selectList(queryWrapper);
        Set<String> userIdSet  =list.stream()
                .map(userSet -> userSet.getId().toString())
                .collect(Collectors.toSet());
        Set<String> usernameSet  =list.stream()
                .map(userSet -> userSet.getUsername())
                .collect(Collectors.toSet());
        //限制100个用户
        Long count = getCountByCreator();
        Long addCount = encryptedUserNames.stream()
                .filter(userName -> !usernameSet.contains(userName))
                .count();
        UserEntity currentUser = userMapper.selectById(user.getId());
        Integer maxGroupMember = currentUser != null ? currentUser.getMaxGroupMember() : null;
        if (maxGroupMember == null || maxGroupMember <= 0) {
            maxGroupMember = 6;
        }
        if(count + addCount > maxGroupMember && addCount > 0){
            return  Collections.singleton("-1");
        }
        for (String userName : encryptedUserNames){
                if(!usernameSet.contains(userName)){
                    UserEntity userEntity = new UserEntity();
                    userEntity.setUsername(userName);
                    userEntity.setRegionId(regionId);
                    userEntity.setCreator(user.getId());
                    userMapper.insert(userEntity);
                    createIds.add(userEntity.getId().toString());
                }
        }
        userIdSet.addAll(createIds);
        return userIdSet;
    }

    @Override
    public void updateLogin(Long userId, Date loginTime,String type) {
        UserEntity user = new UserEntity();
        user.setId(userId);
        if(type.equals("phone")){
            user.setLastTime(loginTime);
        }
        user.setLoginTime(loginTime);
        userMapper.updateById(user);
    }

    @Override
    public Long getCountByCreator() {
        UserInfo user = SessionUserUtils.getUser();
        return userMapper.getCountByCreator(user.getId());
    }

    @Override
    public IPage<AdminUserVO> pageAdminUser(Integer pageNum, Integer pageSize, List<String> regionIds, String username, String realName, String aesKey, String userType) {
        if (StringUtils.isNotBlank(userType) && !"normal".equals(userType) && !"yunwangxiaowei".equals(userType)
                && !"both".equals(userType) && !"admin".equals(userType)) {
            throw new ServiceException("无效的用户类型");
        }
        return userMapper.pageAdminUser(new Page<>(pageNum, pageSize), regionIds, username, realName, aesKey, userType);
    }

    @Override
    public void addAdminUser(AdminUserAddDTO dto) {
        String encryptedUsername = AesEncryptUtil.aesEncrypt(dto.getUsername());
        UserEntity exist = userMapper.getByUsername(encryptedUsername);
        if (exist != null) {
            throw new ServiceException("账号已存在");
        }
        UserEntity userEntity = new UserEntity();
        userEntity.setUsername(encryptedUsername);
        userEntity.setRealName(dto.getRealName());
        userEntity.setRegionId(dto.getRegionId());
        userEntity.setIsCityAccount(1);
        int count = 500;
        String hashAlgorithmName = "SHA-1";
        UUID uuid = Generators.randomBasedGenerator().generate();
        ByteSource salt = ByteSource.Util.bytes(uuid.toString());
        userEntity.setPassword(new SimpleHash(hashAlgorithmName, dto.getPassword(), salt, count).toString());
        userEntity.setSalt(uuid.toString());
        userMapper.insert(userEntity);
    }

    @Override
    public void updateAdminUser(AdminUserEditDTO dto) {
        UserEntity userEntity = userMapper.selectById(dto.getId());
        if (userEntity == null) {
            throw new ServiceException("账号不存在");
        }
        if (dto.getRealName() != null) {
            userEntity.setRealName(dto.getRealName());
        }
        if (dto.getRegionId() != null) {
            userEntity.setRegionId(dto.getRegionId());
        }
        if (StringUtils.isNotBlank(dto.getUsername())) {
            // 仅持有云网小微资源包（名下资源包全部为云网小微类型）的用户支持修改手机号
            Integer yunwangCount = userMapper.isOnlyYunwangResource(dto.getId());
            if (yunwangCount == null || yunwangCount <= 0) {
                throw new ServiceException("仅云网小微用户支持修改手机号");
            }
            String newPhone = dto.getUsername();
            if (!DataUtil.phoneCheck(newPhone)) {
                throw new ServiceException("手机号格式不正确");
            }
            String encryptedPhone = AesEncryptUtil.aesEncrypt(newPhone);
            // 新手机号唯一性校验（与原手机号一致时跳过）
            if (!encryptedPhone.equals(userEntity.getUsername()) && userMapper.getByUsername(encryptedPhone) != null) {
                throw new ServiceException("该手机号已被注册");
            }
            userEntity.setUsername(encryptedPhone);
            userEntity.setUpdateTime(new Date());
        }
        if (StringUtils.isNotBlank(dto.getPassword())) {
            int count = 500;
            String hashAlgorithmName = "SHA-1";
            UUID uuid = Generators.randomBasedGenerator().generate();
            ByteSource salt = ByteSource.Util.bytes(uuid.toString());
            userEntity.setPassword(new SimpleHash(hashAlgorithmName, dto.getPassword(), salt, count).toString());
            userEntity.setSalt(uuid.toString());
        }
        userMapper.updateById(userEntity);
    }

    @Override
    public void deleteAdminUser(Long id) {
        UserEntity userEntity = userMapper.selectById(id);
        if (userEntity == null) {
            throw new ServiceException("账号不存在");
        }
        userEntity.setDeleteStatus(true);
        userMapper.updateById(userEntity);
    }

    @Override
    public void resetPassword(Long id) {
        UserEntity userEntity = userMapper.selectById(id);
        if (userEntity == null) {
            throw new ServiceException("账号不存在");
        }
        int count = 500;
        String hashAlgorithmName = "SHA-1";
        UUID uuid = Generators.randomBasedGenerator().generate();
        ByteSource salt = ByteSource.Util.bytes(uuid.toString());
        userEntity.setPassword(new SimpleHash(hashAlgorithmName, "Tz9!qWx#Rm4&vP", salt, count).toString());
        userEntity.setSalt(uuid.toString());
        userMapper.updateById(userEntity);
    }
}

