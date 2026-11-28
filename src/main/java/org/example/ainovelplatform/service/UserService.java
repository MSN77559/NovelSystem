package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.ainovelplatform.DTO.ChangePasswordDTO;
import org.example.ainovelplatform.DTO.RegisterDTO;
import org.example.ainovelplatform.DTO.UpdateProfileDTO;
import org.example.ainovelplatform.DTO.UserDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.common.Jwt;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.Role;
import org.example.ainovelplatform.entity.User;
import org.example.ainovelplatform.entity.UserRole;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.example.ainovelplatform.mapper.RoleMapper;
import org.example.ainovelplatform.mapper.UserMapper;
import org.example.ainovelplatform.mapper.UserRoleMapper;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private AuthorMapper authorMapper;
    @Autowired
    private RoleMapper roleMapper;
    @Autowired
    private UserRoleMapper userRoleMapper;
    @Autowired
    private Jwt jwt;

    @Transactional
    public void register(RegisterDTO registerDTO) {
        log.info("注册请求: username={}", registerDTO.getUsername());

        User existUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, registerDTO.getUsername()));

        if (existUser != null) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        User newUser = new User();
        newUser.setUsername(registerDTO.getUsername());
        newUser.setNickname(registerDTO.getNickname() != null ? registerDTO.getNickname() : registerDTO.getUsername());
        newUser.setPassword(BCrypt.hashpw(registerDTO.getPassword(), BCrypt.gensalt()));
        newUser.setStatus(1);

        try {
            userMapper.insert(newUser);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        Role userRole = roleMapper.selectOne(
                new LambdaQueryWrapper<Role>().eq(Role::getName, "USER"));
        if (userRole == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ROLE_NOT_INIT);
        }
        UserRole ur = new UserRole();
        ur.setUserId(newUser.getId());
        ur.setRoleId(userRole.getId());
        userRoleMapper.insert(ur);
    }

    public Map<String, Object> login(RegisterDTO loginDTO) {
        log.info("登录请求: username={}", loginDTO.getUsername());
        // 1. 根据用户名查数据库,校验密码
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, loginDTO.getUsername()));
        if (user == null || !BCrypt.checkpw(loginDTO.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        // 2. 检查账号状态
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }

        List<String> roles = getUserRoleCodes(user.getId());

        String token = jwt.generateToken(user.getId(), user.getUsername(), roles);

        Author author = authorMapper.selectOne(
                new LambdaQueryWrapper<Author>()
                        .eq(Author::getUserId, user.getId())
                        .eq(Author::getStatus, 1));

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("roles", roles);
        if (author != null) {
            result.put("authorId", author.getId());
            result.put("penName", author.getPenName());
        }

        return result;
    }

    public UserDTO getUserProfile(Long userId) {
        User user = userMapper.selectById(userId);
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setNickname(user.getNickname());
        dto.setEmail(user.getEmail());
        dto.setStatus(user.getStatus());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setRoles(getUserRoleCodes(userId));
        return dto;
    }

    public void updateProfile(Long userId, UpdateProfileDTO dto) {
        User user = userMapper.selectById(userId);
        if (dto.getNickname() != null) {
            user.setNickname(dto.getNickname());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }
        userMapper.updateById(user);
    }

    public void changePassword(Long userId, ChangePasswordDTO dto) {
        User user = userMapper.selectById(userId);
        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.OLD_PASSWORD_ERROR);
        }
        user.setPassword(BCrypt.hashpw(dto.getNewPassword(), BCrypt.gensalt()));
        userMapper.updateById(user);
    }


    public List<String> getUserRoleCodes(Long userId) {
        List<UserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId));
        if (userRoles.isEmpty()) {
            return List.of();
        }
        List<Long> roleIds = userRoles.stream().map(UserRole::getRoleId).collect(Collectors.toList());
        List<Role> roles = roleMapper.selectBatchIds(roleIds);
        return roles.stream().map(Role::getName).collect(Collectors.toList());
    }

}