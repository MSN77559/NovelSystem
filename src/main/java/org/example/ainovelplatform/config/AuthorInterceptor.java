package org.example.ainovelplatform.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.entity.Author;
import org.example.ainovelplatform.mapper.AuthorMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

@Component
public class AuthorInterceptor implements HandlerInterceptor {

    @Autowired
    private AuthorMapper authorMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        @SuppressWarnings("unchecked")
        List<String> roles = (List<String>) request.getAttribute("roles");

        if (roles == null || !roles.contains("AUTHOR")) {
            throw new BusinessException(ErrorCode.NO_AUTHOR_PERMISSION);
        }

        Long userId = (Long) request.getAttribute("userId");

        Author author = authorMapper.selectOne(
                new LambdaQueryWrapper<Author>()
                        .eq(Author::getUserId, userId)
                        .eq(Author::getStatus, 1));
        if (author == null) {
            throw new BusinessException(ErrorCode.AUTHOR_DATA_ERROR);
        }
        request.setAttribute("authorId", author.getId());

        return true;
    }
}