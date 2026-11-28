package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.ainovelplatform.DTO.AdminOverviewDTO;
import org.example.ainovelplatform.DTO.AuthorDTO;
import org.example.ainovelplatform.DTO.UserDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.entity.Chapter;
import org.example.ainovelplatform.entity.Novel;
import org.example.ainovelplatform.entity.Role;
import org.example.ainovelplatform.entity.User;
import org.example.ainovelplatform.entity.UserRole;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.example.ainovelplatform.mapper.ChapterMapper;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.example.ainovelplatform.mapper.RoleMapper;
import org.example.ainovelplatform.mapper.UserMapper;
import org.example.ainovelplatform.mapper.UserRoleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdminService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private RoleMapper roleMapper;
    @Autowired
    private UserRoleMapper userRoleMapper;
    @Autowired
    private AuthorMapper authorMapper;
    @Autowired
    private UserService userService;

    @Autowired
    private NovelMapper novelMapper;
    @Autowired
    private ChapterMapper chapterMapper;

    public AdminOverviewDTO overview() {
        return new AdminOverviewDTO(
                userMapper.selectCount(null),
                authorMapper.selectCount(new LambdaQueryWrapper<Author>().eq(Author::getStatus, 0)),
                novelMapper.selectCount(new LambdaQueryWrapper<Novel>().eq(Novel::getStatus, Novel.PENDING_REVIEW)),
                chapterMapper.selectCount(new LambdaQueryWrapper<Chapter>().eq(Chapter::getStatus, Chapter.PENDING_REVIEW)));
    }

    public IPage<UserDTO> listUsers(int page, int size, String keyword) {
        Page<User> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(User::getUsername, keyword)
                    .or()
                    .like(User::getNickname, keyword);
        }
        wrapper.orderByDesc(User::getCreatedAt);

        IPage<User> userPage = userMapper.selectPage(pageParam, wrapper);

        return userPage.convert(user -> {
            UserDTO dto = new UserDTO();
            dto.setId(user.getId());
            dto.setUsername(user.getUsername());
            dto.setNickname(user.getNickname());
            dto.setEmail(user.getEmail());
            dto.setStatus(user.getStatus());
            dto.setCreatedAt(user.getCreatedAt());
            dto.setRoles(userService.getUserRoleCodes(user.getId()));
            return dto;
        });
    }

    public void updateUserStatus(Long operatorId, Long targetUserId, Integer status) {
        if (operatorId.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.CANNOT_MODIFY_SELF_STATUS);
        }
        if (status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.STATUS_VALUE_INVALID);
        }
        User user = userMapper.selectById(targetUserId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        user.setStatus(status);
        userMapper.updateById(user);
        log.info("管理员{}修改用户{}状态为{}", operatorId, targetUserId, status);
    }

    @Transactional
    public void updateUserRoles(Long operatorId, Long targetUserId, List<String> roleCodes) {
        if (operatorId.equals(targetUserId)) {
            List<String> currentRoles = userService.getUserRoleCodes(operatorId);
            boolean currentlyAdmin = currentRoles.contains("ADMIN");
            boolean willBeAdmin = roleCodes.contains("ADMIN");
            if (currentlyAdmin && !willBeAdmin) {
                throw new BusinessException(ErrorCode.CANNOT_REMOVE_SELF_ADMIN);
            }
        }

        User user = userMapper.selectById(targetUserId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        List<Role> allRoles = roleMapper.selectList(null);
        java.util.Map<String, Long> codeToId = allRoles.stream()
                .collect(Collectors.toMap(Role::getName, Role::getId));

        for (String code : roleCodes) {
            if (!codeToId.containsKey(code)) {
                throw new BusinessException(ErrorCode.ROLE_CODE_NOT_FOUND,
                        "角色编码不存在: " + code);
            }
        }

        userRoleMapper.delete(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, targetUserId));

        for (String code : roleCodes) {
            UserRole ur = new UserRole();
            ur.setUserId(targetUserId);
            ur.setRoleId(codeToId.get(code));
            userRoleMapper.insert(ur);
        }

        log.info("管理员{}修改用户{}角色为{}", operatorId, targetUserId, roleCodes);
    }

    public IPage<AuthorDTO> listAuthorApplications(int page, int size) {
        Page<Author> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Author> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Author::getStatus, 0);
        wrapper.orderByDesc(Author::getCreatedAt, Author::getId);
        IPage<Author> authorPage = authorMapper.selectPage(pageParam, wrapper);
        return authorPage.convert(this::toAuthorDTO);
    }

    @Transactional
    public void reviewAuthor(Long operatorId, Long authorId, Integer status) {
        Author author = authorMapper.selectById(authorId);
        if (author == null) {
            throw new BusinessException(ErrorCode.AUTHOR_RECORD_NOT_FOUND);
        }
        if (author.getStatus() != 0) {
            throw new BusinessException(ErrorCode.APPLICATION_ALREADY_PROCESSED,
                    "该申请已处理，当前状态: " + author.getStatus());
        }
        if (status != 1 && status != 2) {
            throw new BusinessException(ErrorCode.REVIEW_STATUS_INVALID);
        }
        int updated = authorMapper.update(null, new LambdaUpdateWrapper<Author>()
                .eq(Author::getId, authorId)
                .eq(Author::getStatus, 0)
                .set(Author::getStatus, status));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.APPLICATION_ALREADY_PROCESSED);
        }

        if (status == 1) {
            Role authorRole = roleMapper.selectOne(
                    new LambdaQueryWrapper<Role>().eq(Role::getName, "AUTHOR"));
            if (authorRole == null) {
                throw new BusinessException(ErrorCode.SYSTEM_AUTHOR_ROLE_NOT_INIT);
            }
            UserRole existingUserRole = userRoleMapper.selectOne(
                    new LambdaQueryWrapper<UserRole>()
                            .eq(UserRole::getUserId, author.getUserId())
                            .eq(UserRole::getRoleId, authorRole.getId()));
            if (existingUserRole == null) {
                UserRole userRole = new UserRole();
                userRole.setUserId(author.getUserId());
                userRole.setRoleId(authorRole.getId());
                userRoleMapper.insert(userRole);
            }
        }

        log.info("管理员{}审核作者申请id={}，结果={}", operatorId, authorId, status == 1 ? "通过" : "拒绝");
    }

    private AuthorDTO toAuthorDTO(Author author) {
        AuthorDTO dto = new AuthorDTO();
        dto.setId(author.getId());
        dto.setUserId(author.getUserId());
        dto.setPenName(author.getPenName());
        dto.setIntroduction(author.getIntroduction());
        dto.setStatus(author.getStatus());
        dto.setCreatedAt(author.getCreatedAt());
        User user = userMapper.selectById(author.getUserId());
        if (user != null) {
            dto.setUsername(user.getUsername());
        }
        return dto;
    }
}
