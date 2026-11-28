create table if not exists category
(
	id bigint auto_increment comment '分类ID'
		primary key,
	name varchar(50) not null comment '分类名称',
	description varchar(255) null,
	parent_id bigint null comment '父分类ID',
	level tinyint not null comment '1一级分类，2二级分类',
	sort_order int default 0 not null comment '排序',
	status tinyint default 0 not null comment '0启用，1禁用',
	constraint fk_category_parent
		foreign key (parent_id) references category (id)
);

create table if not exists chapter
(
	id bigint not null
		primary key,
	novel_id bigint not null,
	chapter_no int not null,
	title varchar(200) not null,
	content longtext not null,
	word_count int default 0 not null,
	is_free tinyint default 1 not null,
	price decimal(10,2) default 0.00 not null,
	created_at datetime default CURRENT_TIMESTAMP not null,
	updated_at datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
	status int default 0 null comment '0草稿 1待审核 2拒绝 3已发布 4已下架',
	rejected_reason varchar(500) null comment '拒绝原因',
	constraint uk_novel_chapter
		unique (novel_id, chapter_no)
);

create table if not exists comment
(
	id bigint not null
		primary key,
	user_id bigint not null,
	novel_id bigint not null,
	chapter_id bigint null,
	root_id bigint null,
	parent_id bigint null,
	reply_to_user_id bigint null,
	content varchar(1000) not null,
	status tinyint default 1 not null,
	created_at datetime default CURRENT_TIMESTAMP not null,
	updated_at datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP
);

create table if not exists favorite
(
	id bigint auto_increment
		primary key,
	user_id bigint not null,
	novel_id bigint not null,
	created_at datetime default CURRENT_TIMESTAMP not null,
	constraint user_id
		unique (user_id, novel_id)
);

create table if not exists novel_category
(
	novel_id bigint not null,
	category_id bigint not null,
	primary key (novel_id, category_id)
);

create table if not exists reading_history
(
	id bigint auto_increment
		primary key,
	user_id bigint not null,
	novel_id bigint not null,
	chapter_id bigint not null,
	progress int default 0 not null,
	last_read_at datetime default CURRENT_TIMESTAMP not null,
	constraint uk_user_novel
		unique (user_id, novel_id)
);

create table if not exists role
(
	id bigint auto_increment
		primary key,
	name varchar(50) not null,
	constraint name
		unique (name)
);

create table if not exists user
(
	id bigint not null
		primary key,
	username varchar(50) not null,
	nickname varchar(50) not null,
	password varchar(255) not null,
	email varchar(100) null,
	status tinyint default 1 not null,
	created_at datetime default CURRENT_TIMESTAMP not null,
	constraint nickname
		unique (nickname),
	constraint username
		unique (username)
);

create table if not exists author
(
	id bigint auto_increment
		primary key,
	user_id bigint not null,
	pen_name varchar(50) not null,
	introduction text null,
	status tinyint default 0 not null comment '0待审核 1已通过 2已拒绝',
	created_at datetime default CURRENT_TIMESTAMP not null,
	constraint user_id
		unique (user_id),
	constraint fk_author_user
		foreign key (user_id) references user (id)
);

create table if not exists novel
(
	id bigint not null
		primary key,
	author_id bigint not null,
	category_id bigint null,
	title varchar(100) not null,
	cover varchar(500) null,
	introduction text null,
	status tinyint default 0 not null comment '状态:0草稿 1待审核 2拒绝 3已发布 4完结 5下架',
	rejected_reason varchar(500) null,
	word_count int default 0 not null,
	chapter_count int default 0 not null,
	view_count bigint default 0 not null,
	favorite_count bigint default 0 not null,
	comment_count bigint default 0 not null,
	created_at datetime default CURRENT_TIMESTAMP not null,
	updated_at datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
	score decimal(3,1) default 0.0 not null comment '小说评分，0-10分',
	constraint fk_novel_author
		foreign key (author_id) references author (id)
);

create index idx_novel_author
	on novel (author_id);

create index idx_novel_hot
	on novel (favorite_count, view_count);

create index idx_novel_status
	on novel (status);

create table if not exists user_role
(
	user_id bigint not null,
	role_id bigint not null,
	primary key (user_id, role_id),
	constraint fk_user_role_role
		foreign key (role_id) references role (id)
);