-- ========== novel 表：旧 status 映射到新 status ==========
-- Legacy (script.sql): 0草稿 1连载 2完结 3下架
-- New    (Novel.java): 0草稿 1待审核 2拒绝 3已发布 4完结 5下架
UPDATE novel
SET status = CASE status
    WHEN 1 THEN 3 -- 连载 → 已发布
    WHEN 2 THEN 4 -- 完结 → 完结
    WHEN 3 THEN 5 -- 下架 → 下架
    ELSE status
END
WHERE status IN (1, 2, 3);

-- novel: 修改默认值和注释
ALTER TABLE novel MODIFY COLUMN status tinyint default 0 not null comment '状态:0草稿 1待审核 2拒绝 3已发布 4完结 5下架';

-- ========== author 表：修改默认值和注释 ==========
-- Legacy (script.sql): default 1, 无注释
-- New    (Author.java): 0待审核 1已通过 2已拒绝, default 0
ALTER TABLE author MODIFY COLUMN status tinyint default 0 not null comment '0待审核 1已通过 2已拒绝';

-- ========== role 表：初始化角色数据 ==========
INSERT INTO role (name)
VALUES ('USER'), ('AUTHOR'), ('ADMIN')
ON DUPLICATE KEY UPDATE name = VALUES(name);