create table if not exists author_follow
(
    id bigint auto_increment
        primary key,
    user_id bigint not null,
    author_id bigint not null,
    created_at datetime default CURRENT_TIMESTAMP not null,
    constraint uk_user_author
        unique (user_id, author_id),
    constraint fk_author_follow_user
        foreign key (user_id) references user (id),
    constraint fk_author_follow_author
        foreign key (author_id) references author (id)
);

create index idx_author_follow_author
    on author_follow (author_id);

alter table author add column follower_count bigint default 0 not null;