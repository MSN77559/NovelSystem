package org.example.ainovelplatform.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.ainovelplatform.mapper.NovelMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.PrivateKey;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ViewCountService {

    private final StringRedisTemplate redisTemplate;
    private final NovelMapper novelMapper;

    private static final String VIEW_KEY_PREFIX = "novel:view:";
    private static final String VIEW_HASH_KEY   = "novel:view:delta";    // 增量收集桶
    private static final String VIEW_FLUSH_KEY  = "novel:view:flushing";

    /**
     * 用户浏览时调用：Redis 原子 +1
     */
    public void increment(Long novelId) {
        try {
            redisTemplate.opsForHash().increment(VIEW_HASH_KEY, novelId.toString(), 1);
        } catch (Exception e) {
            log.warn("Redis阅读量计数失败 novelId={}库", novelId, e);
        }
    }

    /**
     * 定时任务调用：原子换桶后从容落库
     */
    public void flushToDatabase() {
        // 0. 先检查源 key 是否存在：Redis 的 RENAMENX 在源 key 不存在时会抛出
        //    "ERR no such key" 异常（而非返回 0），需要提前规避
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(VIEW_HASH_KEY))) {
            return; // 本轮没有增量（key 不存在），无事可做
        }
        // 1. RENAME 是原子操作：改名成功的瞬间，新的 INCR 会写到全新的 VIEW_HASH_KEY 上，
        //    与本次落库过程完全隔离 —— 不存在"读到和删除之间丢数据"的窗口
        Boolean renamed;
        try {
            renamed = redisTemplate.renameIfAbsent(VIEW_HASH_KEY, VIEW_FLUSH_KEY);
        } catch (Exception e) {
            log.warn("换桶失败，可能源 key 已被并发处理或不存在", e);
            return;
        }
        if (!Boolean.TRUE.equals(renamed)) {
            return; // 目标 key 已存在（上一轮未清理完），本轮跳过
        }
        processFlushBucket();
    }

    public void processFlushBucket(){
        Map<Object, Object> deltas = redisTemplate.opsForHash().entries(VIEW_FLUSH_KEY);

        // 3. 逐条落库，落一条删一个字段（崩溃恢复时只重放未完成的字段）
        for (Map.Entry<Object, Object> entry : deltas.entrySet()) {
            Long novelId;
            try {
                novelId = Long.parseLong((String) entry.getKey());
            } catch (NumberFormatException e) {
                log.warn("非法hash field: {}", entry.getKey());
                redisTemplate.opsForHash().delete(VIEW_FLUSH_KEY, entry.getKey());
                continue;
            }
            long delta = Long.parseLong(entry.getValue().toString());
            if (delta <= 0) {
                redisTemplate.opsForHash().delete(VIEW_FLUSH_KEY, entry.getKey());
                continue;
            }
            try {
                novelMapper.incrementViewCount(novelId, delta);
                redisTemplate.opsForHash().delete(VIEW_FLUSH_KEY, entry.getKey());
                log.debug("同步阅读增量 novelId={}, delta={}", novelId, delta);
            } catch (Exception e) {
                // 不删 field，留着下次启动恢复重放
                log.error("阅读增量落库失败 novelId={}, delta={}", novelId, delta, e);
            }
        }
    }

    /**
     * 应用启动时恢复：上一轮如果在 RENAME 之后崩溃，flushing 桶里还有未落库数据
     */
    @PostConstruct
    public void recoverOnStartup() {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(VIEW_FLUSH_KEY))) {
            log.warn("检测到上次落库未完成的中转桶，启动恢复");
            processFlushBucket(); // 复用上面的落库循环（不重命名，直接处理 VIEW_FLUSH_KEY）
        }
    }
}