package org.example.ainovelplatform.common;

public class Constant {
    //黑名单前缀
    public static final String JWT_BLACKLIST_PREFIX = "jwt:blacklist:";

    // JWT 过期时间，单位秒
    public static final long JWT_EXPIRE = 24 * 60 * 60L;

    //创建章节分布式锁前缀
    public static final String CHAPTER_CREATE_LOCK_PREFIX = "lock:chapter:create:";
    //创建章节分布式锁超时时间，单位秒
    public static final long CHAPTER_CREATE_LOCK_EXPIRE = 10L;



    //小说收藏数更新锁（保护 favoriteCount 的 read-modify-write）
    public static final String NOVEL_FAVORITE_LOCK_PREFIX = "lock:novel:favorite:";
    //收藏操作锁：粒度 userId:novelId，防止同一用户对同一小说的 add/remove 并发导致计数不一致
    public static final String FAVORITE_OP_LOCK_PREFIX = "lock:favorite:op:";
    //小说评论数更新锁（保护 commentCount 的 read-modify-write）
    public static final String NOVEL_COMMENT_LOCK_PREFIX = "lock:novel:comment:";
    //作者粉丝数更新锁（保护 followerCount 的 read-modify-write）
    public static final String AUTHOR_FOLLOWER_LOCK_PREFIX = "lock:author:follower:";
    //关注操作锁：粒度 userId:authorId，防止同一用户对同一作者的 follow/unfollow 并发导致计数不一致
    public static final String AUTHOR_FOLLOW_OP_LOCK_PREFIX = "lock:author:follow:op:";
    //锁等待时间（秒）：线程最多等多久拿不到锁就放弃
    public static final long NOVEL_STATS_LOCK_WAIT_SECONDS = 3L;
    //锁持有时间传 -1 时 Redisson 看门狗自动续期（每 10s 续到 30s）
    public static final long REDISSON_WATCHDOG_LEASE_TIME = -1L;
}