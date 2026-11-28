package org.example.ainovelplatform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.example.ainovelplatform.DTO.ChangePasswordDTO;
import org.example.ainovelplatform.DTO.RegisterDTO;
import org.example.ainovelplatform.DTO.UpdateProfileDTO;
import org.example.ainovelplatform.DTO.UserDTO;
import org.example.ainovelplatform.common.Constant;
import org.example.ainovelplatform.common.Jwt;
import org.example.ainovelplatform.common.Result;
import org.example.ainovelplatform.service.AuthorFollowService;
import org.example.ainovelplatform.service.AuthorService;
import org.example.ainovelplatform.DTO.ReadingHistoryDTO;
import org.example.ainovelplatform.service.FavoriteService;
import org.example.ainovelplatform.service.ReadingHistoryService;
import org.example.ainovelplatform.service.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.example.ainovelplatform.DTO.FavoriteDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.TimeUnit;


@RestController
@Tag(name = "用户", description = "用户注册/登录/个人信息/收藏/阅读历史")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private FavoriteService favoriteService;

    @Autowired
    private AuthorFollowService authorFollowService;

    @Autowired
    private AuthorService authorService;

    @Autowired
    private ReadingHistoryService readingHistoryService;

    @Autowired
    private Jwt jwt;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @PostMapping("/auth/register")
    @Operation(summary = "用户注册")
    public Result<String> register(@RequestBody @Valid RegisterDTO registerDTO){

        userService.register(registerDTO);

        return Result.success();
    }

    @PostMapping("/auth/login")
    @Operation(summary = "用户登录", description = "返回包含 token 和用户信息的 Map")
    public Result<Map<String, Object>> login(@RequestBody @Valid RegisterDTO loginDTO) {
        Map<String, Object> result = userService.login(loginDTO);
        return Result.success(result);
    }

    @PostMapping("/logout")
    @Operation(summary = "用户登出", description = "将当前 JWT 加入黑名单")
    public Result<String> logout(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            try {
                String jti = jwt.getTokenId(token);
                long remainMillis = jwt.getExpirationMillis(token) - System.currentTimeMillis();

                //加入黑名单
                if (remainMillis > 0 && jti != null) {
                    redisTemplate.opsForValue().set(
                            Constant.JWT_BLACKLIST_PREFIX + jti,
                            "1",
                            remainMillis,
                            TimeUnit.MILLISECONDS
                    );
                }
            } catch (Exception ignored) {
            }
        }
        return Result.success();
    }

    @GetMapping("/users/me")
    @Operation(summary = "获取当前用户信息")
    public Result<UserDTO> getProfile(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        UserDTO profile = userService.getUserProfile(userId);
        return Result.success(profile);
    }

    @PutMapping("/users/me")
    @Operation(summary = "更新当前用户信息")
    public Result<String> updateProfile(HttpServletRequest request, @RequestBody UpdateProfileDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        userService.updateProfile(userId, dto);
        return Result.success();
    }

    @PutMapping("/users/me/password")
    @Operation(summary = "修改密码")
    public Result<String> changePassword(HttpServletRequest request, @RequestBody @Valid ChangePasswordDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        userService.changePassword(userId, dto);
        return Result.success();
    }

    @PostMapping("/user/favorites/{novelId}")
    @Operation(summary = "添加收藏")
    public Result<String> addFavorite(HttpServletRequest request,
                                      @Parameter(description = "小说ID") @PathVariable Long novelId) {
        Long userId = (Long) request.getAttribute("userId");
        favoriteService.addFavorite(userId, novelId);
        return Result.success();
    }

    @DeleteMapping("/user/favorites/{novelId}")
    @Operation(summary = "取消收藏")
    public Result<String> removeFavorite(HttpServletRequest request,
                                         @Parameter(description = "小说ID") @PathVariable Long novelId) {
        Long userId = (Long) request.getAttribute("userId");
        favoriteService.removeFavorite(userId, novelId);
        return Result.success();
    }

    @GetMapping("/user/favorites")
    @Operation(summary = "收藏列表")
    public Result<IPage<FavoriteDTO>> listFavorites(
            HttpServletRequest request,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "分类ID（可选）") @RequestParam(required = false) Long categoryId) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(favoriteService.listFavorites(userId, page, size, categoryId));
    }

       @GetMapping("/user/favorites/{novelId}/check")
    @Operation(summary = "检查是否已收藏")
    public Result<Boolean> checkFavorite(HttpServletRequest request,
                                         @Parameter(description = "小说ID") @PathVariable Long novelId) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(favoriteService.isFavorited(userId, novelId));
    }

    @GetMapping("/user/followed-authors/{authorId}/check")
    @Operation(summary = "检查是否已关注作者")
    public Result<Boolean> checkAuthorFollow(HttpServletRequest request, @PathVariable Long authorId) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(authorFollowService.isFollowing(userId, authorId));
    }

    @PostMapping("/user/followed-authors/{authorId}")
    @Operation(summary = "关注作者，返回关注人数")
    public Result<Long> followAuthor(HttpServletRequest request, @PathVariable Long authorId) {
        Long userId = (Long) request.getAttribute("userId");
        authorFollowService.follow(userId, authorId);
        return Result.success(authorService.getPublicProfile(authorId).followerCount());
    }

    @DeleteMapping("/user/followed-authors/{authorId}")
    @Operation(summary = "取消关注作者，返回关注人数")
    public Result<Long> unfollowAuthor(HttpServletRequest request, @PathVariable Long authorId) {
        Long userId = (Long) request.getAttribute("userId");
        authorService.getPublicProfile(authorId);
        authorFollowService.unfollow(userId, authorId);
        return Result.success(authorService.getPublicProfile(authorId).followerCount());
    }

    @PostMapping("/user/reading-history")
    @Operation(summary = "新增/更新阅读历史")
    public Result<String> upsertReadingHistory(HttpServletRequest request, @RequestBody ReadingHistoryDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        readingHistoryService.upsert(userId, dto.getNovelId(), dto.getChapterId(), dto.getProgress());
        return Result.success();
    }

    @GetMapping("/user/reading-history")
    @Operation(summary = "阅读历史列表")
    public Result<IPage<ReadingHistoryDTO>> listReadingHistory(
            HttpServletRequest request,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(readingHistoryService.listRecent(userId, page, size));
    }

    @DeleteMapping("/user/reading-history/{novelId}")
    @Operation(summary = "删除阅读历史")
    public Result<String> deleteReadingHistory(HttpServletRequest request,
                                               @Parameter(description = "小说ID") @PathVariable Long novelId) {
        Long userId = (Long) request.getAttribute("userId");
        readingHistoryService.delete(userId, novelId);
        return Result.success();
    }

}
