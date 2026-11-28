package org.example.ainovelplatform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import org.example.ainovelplatform.DTO.CategoryDTO;
import org.example.ainovelplatform.common.BusinessException;
import org.example.ainovelplatform.common.CacheEnum;
import org.example.ainovelplatform.common.ErrorCode;
import org.example.ainovelplatform.common.caffeineCacheRegistry;
import org.example.ainovelplatform.entity.Category;
import org.example.ainovelplatform.mapper.CategoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final caffeineCacheRegistry caffeineCacheRegistry;

    private static final String CATEGORY_LIST_KEY = "all";

    @Autowired
    private CategoryMapper categoryMapper;

    public List<Category> listAll() {

        Cache<Object, Object> cache =
                caffeineCacheRegistry.getCache(CacheEnum.CATEGORY_LIST);

        @SuppressWarnings("unchecked")
        List<Category> categories = (List<Category>) cache.get(
                CATEGORY_LIST_KEY,
                key -> {//本地缓存没找到就找数据库
                    LambdaQueryWrapper<Category> wrapper =
                            new LambdaQueryWrapper<>();

                    wrapper.eq(Category::getStatus, Category.STATUS_ENABLED)
                            .orderByAsc(Category::getSortOrder)
                            .orderByAsc(Category::getId);

                    return categoryMapper.selectList(wrapper);
                }
        );

        return categories;
    }

    private void evictCategoryListCache() {
        caffeineCacheRegistry
                .getCache(CacheEnum.CATEGORY_LIST)
                .invalidate(CATEGORY_LIST_KEY);//删除指定 Key 的缓存
    }

    public Category getById(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    public List<Category> listAllForAdmin() {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId);
        return categoryMapper.selectList(wrapper);
    }

    public void create(CategoryDTO dto) {
        // 1. 根据 parentId 计算 level
        Integer level;
        if (dto.getParentId() == null) {
            level = 1;
        } else {
            Category parent = categoryMapper.selectById(dto.getParentId());
            if (parent == null) {
                throw new BusinessException(ErrorCode.PARENT_CATEGORY_NOT_FOUND);
            }
            level = parent.getLevel() + 1;
        }

        // 2. 同级名称唯一
        checkNameUnique(dto.getName(), dto.getParentId(), null);

        Category category = new Category();
        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        category.setParentId(dto.getParentId());
        category.setLevel(level);
        category.setSortOrder(dto.getSort() != null ? dto.getSort() : 0);
        category.setStatus(Category.STATUS_ENABLED);
        categoryMapper.insert(category);

        evictCategoryListCache();
        log.info("新增分类: {}, parentId={}, level={}", dto.getName(), dto.getParentId(), level);
    }

    public void update(Long id, CategoryDTO dto) {
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.CATEGORY_NOT_FOUND);
        }

        // 1. 更新 parentId 时重新计算 level
        if (dto.getParentId() != null && !dto.getParentId().equals(existing.getParentId())) {
            Integer level;
            if (dto.getParentId() == null) {
                level = 1;
            } else {
                Category parent = categoryMapper.selectById(dto.getParentId());
                if (parent == null) {
                    throw new BusinessException(ErrorCode.PARENT_CATEGORY_NOT_FOUND);
                }
                // 不能把分类移到自己的子孙下面
                if (isDescendant(id, dto.getParentId())) {
                    throw new BusinessException(ErrorCode.CATEGORY_CANNOT_MOVE_TO_CHILD);
                }
                level = parent.getLevel() + 1;
            }
            existing.setParentId(dto.getParentId());
            existing.setLevel(level);
        }

        // 2. 同级名称唯一
        checkNameUnique(dto.getName(), existing.getParentId(), id);

        existing.setName(dto.getName());
        existing.setDescription(dto.getDescription());
        if (dto.getSort() != null) {
            existing.setSortOrder(dto.getSort());
        }
        categoryMapper.updateById(existing);
        evictCategoryListCache();
        log.info("修改分类id={}", id);
    }

    public void updateStatus(Long id, Integer status) {
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.STATUS_VALUE_INVALID);
        }
        existing.setStatus(status);
        categoryMapper.updateById(existing);
        evictCategoryListCache();
        log.info("修改分类id={}状态为{}", id, status);
    }

    public void delete(Long id) {
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.CATEGORY_NOT_FOUND);
        }

        // 检查是否有子分类
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getParentId, id);
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ErrorCode.CATEGORY_HAS_CHILDREN);
        }

        existing.setStatus(1);
        categoryMapper.updateById(existing);
        evictCategoryListCache();
        log.info("删除(停用)分类id={}", id);
    }

    /**
     * 判断 target 是否为 ancestor 的子孙分类
     */
    private boolean isDescendant(Long ancestorId, Long targetId) {
        Category current = categoryMapper.selectById(targetId);
        while (current != null && current.getParentId() != null) {
            if (current.getParentId().equals(ancestorId)) {
                return true;
            }
            current = categoryMapper.selectById(current.getParentId());
        }
        return false;
    }

    /**
     * 同一父分类下名称唯一（不同父分类可以有同名子分类）
     */
    private void checkNameUnique(String name, Long parentId, Long excludeId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getName, name)
               .eq(parentId == null, Category::getParentId, null)
               .eq(parentId != null, Category::getParentId, parentId);
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ErrorCode.CATEGORY_NAME_DUPLICATE);
        }
    }
}