-- =====================================================================
-- 课后服务教学管理系统 · 数据库设计（MySQL 8.0）
-- 共 35 张表，划分为 7 个业务域：系统 / 组织 / 学籍 / 教务 / 内容 / 激励 / 辅助
-- 字符集 utf8mb4，引擎 InnoDB，所有表含 create_time / update_time / deleted 逻辑删除
-- =====================================================================
CREATE DATABASE IF NOT EXISTS after_school DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE after_school;

SET NAMES utf8mb4;

-- ============================ 一、系统域（11 张） ============================
CREATE TABLE sys_user (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(50)  NOT NULL COMMENT '登录账号',
  password      VARCHAR(100) NOT NULL COMMENT '密码（MD5，生产建议 BCrypt）',
  real_name     VARCHAR(50)  NOT NULL COMMENT '姓名',
  phone         VARCHAR(20)           COMMENT '手机号',
  avatar        VARCHAR(255)          COMMENT '头像',
  school_id     BIGINT                COMMENT '所属学校，NULL 表示全局',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  last_login_at DATETIME              COMMENT '最近登录时间',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  UNIQUE KEY uk_username (username),
  KEY idx_school (school_id)
) COMMENT '系统用户';

CREATE TABLE sys_role (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_name   VARCHAR(50) NOT NULL COMMENT '角色名称',
  role_code   VARCHAR(50) NOT NULL COMMENT '角色编码',
  description VARCHAR(255)         COMMENT '角色说明',
  data_scope  TINYINT     NOT NULL DEFAULT 1 COMMENT '1 全部 2 本校 3 本人任教班级',
  status      TINYINT     NOT NULL DEFAULT 1,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  UNIQUE KEY uk_role_code (role_code)
) COMMENT '角色';

CREATE TABLE sys_permission (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  parent_id   BIGINT      NOT NULL DEFAULT 0 COMMENT '父级 ID，0 为根',
  perm_name   VARCHAR(50) NOT NULL COMMENT '权限名称',
  perm_code   VARCHAR(100) NOT NULL COMMENT '权限标识，如 work:audit',
  perm_type   TINYINT     NOT NULL DEFAULT 1 COMMENT '1 菜单 2 按钮 3 接口',
  path        VARCHAR(150)         COMMENT '前端路由 / 接口路径',
  icon        VARCHAR(50),
  sort        INT         NOT NULL DEFAULT 0,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_perm_code (perm_code)
) COMMENT '权限（菜单 + 按钮 + 接口）';

CREATE TABLE sys_user_role (
  id      BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  UNIQUE KEY uk_user_role (user_id, role_id)
) COMMENT '用户-角色';

CREATE TABLE sys_role_permission (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_id       BIGINT NOT NULL,
  permission_id BIGINT NOT NULL,
  UNIQUE KEY uk_role_perm (role_id, permission_id)
) COMMENT '角色-权限';

CREATE TABLE sys_user_token (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id      BIGINT       NOT NULL,
  refresh_token VARCHAR(255) NOT NULL,
  expire_time  DATETIME     NOT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_user (user_id)
) COMMENT '刷新令牌';

CREATE TABLE sys_operation_log (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT,
  username    VARCHAR(50),
  module      VARCHAR(50)  COMMENT '业务模块',
  action      VARCHAR(255) COMMENT '操作内容',
  uri         VARCHAR(255),
  method      VARCHAR(10),
  params      TEXT,
  ip          VARCHAR(64),
  cost_ms     INT,
  status      TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_time (create_time),
  KEY idx_user (user_id)
) COMMENT '操作日志';

CREATE TABLE sys_config (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  config_key   VARCHAR(100) NOT NULL,
  config_value VARCHAR(500) NOT NULL,
  remark       VARCHAR(255),
  create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_key (config_key)
) COMMENT '系统参数';

CREATE TABLE sys_dict (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  dict_code   VARCHAR(80)  NOT NULL COMMENT '字典编码',
  dict_name   VARCHAR(80)  NOT NULL COMMENT '字典名称',
  status      TINYINT      NOT NULL DEFAULT 1,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_dict_code (dict_code)
) COMMENT '数据字典';

CREATE TABLE sys_dict_item (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  dict_id     BIGINT       NOT NULL,
  item_label  VARCHAR(80)  NOT NULL,
  item_value  VARCHAR(80)  NOT NULL,
  sort        INT          NOT NULL DEFAULT 0,
  status      TINYINT      NOT NULL DEFAULT 1,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_dict (dict_id)
) COMMENT '字典项';

CREATE TABLE sys_login_log (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  username    VARCHAR(50),
  ip          VARCHAR(64),
  device      VARCHAR(100),
  location    VARCHAR(100),
  status      TINYINT NOT NULL DEFAULT 1 COMMENT '1 成功 0 失败',
  message     VARCHAR(255),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_time (create_time)
) COMMENT '登录日志';

-- ============================ 二、组织域（2 张） ============================
CREATE TABLE school (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_name VARCHAR(100) NOT NULL,
  school_code VARCHAR(50)  NOT NULL,
  address     VARCHAR(255),
  contact     VARCHAR(50),
  phone       VARCHAR(30),
  status      TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_school_code (school_code)
) COMMENT '学校';

CREATE TABLE school_class (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id       BIGINT       NOT NULL,
  grade           VARCHAR(30)  NOT NULL COMMENT '年级',
  class_name      VARCHAR(50)  NOT NULL COMMENT '班级名称',
  head_teacher_id BIGINT                COMMENT '班主任（sys_user.id）',
  room            VARCHAR(50)           COMMENT '教室',
  student_count   INT          NOT NULL DEFAULT 0,
  status          TINYINT      NOT NULL DEFAULT 1,
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted         TINYINT      NOT NULL DEFAULT 0,
  KEY idx_school (school_id)
) COMMENT '行政班级';

-- ============================ 三、学籍域（3 张） ============================
CREATE TABLE student (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_no   VARCHAR(30)  NOT NULL COMMENT '学号',
  student_name VARCHAR(50)  NOT NULL,
  gender       VARCHAR(4)   NOT NULL DEFAULT '男',
  class_id     BIGINT       NOT NULL,
  school_id    BIGINT       NOT NULL,
  guardian     VARCHAR(50)           COMMENT '监护人',
  guardian_phone VARCHAR(20),
  bind_status  TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未绑定 1 已绑定',
  points       INT          NOT NULL DEFAULT 0 COMMENT '累计可用积分（冗余字段）',
  status       TINYINT      NOT NULL DEFAULT 1,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  UNIQUE KEY uk_student_no (student_no),
  KEY idx_class (class_id)
) COMMENT '学生学籍';

CREATE TABLE user_student_relation (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL COMMENT '家长用户',
  student_id  BIGINT       NOT NULL,
  relation    VARCHAR(20)  NOT NULL DEFAULT '家长',
  is_default  TINYINT      NOT NULL DEFAULT 1,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_student (user_id, student_id)
) COMMENT '家长-学生关系';

CREATE TABLE bind_log (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id  BIGINT      NOT NULL,
  user_id     BIGINT,
  student_no  VARCHAR(30),
  guardian    VARCHAR(50),
  phone       VARCHAR(20),
  openid      VARCHAR(100),
  status      VARCHAR(20) NOT NULL DEFAULT '成功',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_student (student_id)
) COMMENT '学号绑定日志';

-- ============================ 四、教务域（4 张） ============================
CREATE TABLE course (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  course_code   VARCHAR(30)  NOT NULL,
  course_name   VARCHAR(100) NOT NULL,
  category      VARCHAR(30)  NOT NULL COMMENT '课程类别（字典 course_category）',
  teacher_id    BIGINT       NOT NULL COMMENT '授课教师（sys_user.id）',
  total_lesson  INT          NOT NULL DEFAULT 16,
  term          VARCHAR(50),
  cover         VARCHAR(255),
  intro         TEXT,
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 开课中 2 已结课',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  UNIQUE KEY uk_course_code (course_code),
  KEY idx_teacher (teacher_id)
) COMMENT '课程';

CREATE TABLE course_class (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  course_id    BIGINT      NOT NULL,
  class_id     BIGINT      NOT NULL,
  teacher_id   BIGINT      NOT NULL,
  lesson_total INT         NOT NULL DEFAULT 16,
  finished     INT         NOT NULL DEFAULT 0 COMMENT '已完成课时数',
  weekday      VARCHAR(10),
  time_range   VARCHAR(30),
  start_date   DATE,
  end_date     DATE,
  status       TINYINT     NOT NULL DEFAULT 1,
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_course_class (course_id, class_id)
) COMMENT '课程-班级（排课关系）';

CREATE TABLE student_course (
  id         BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  course_id  BIGINT NOT NULL,
  class_id   BIGINT NOT NULL,
  join_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_student_course (student_id, course_id)
) COMMENT '学生选课';

CREATE TABLE lesson (
  id             BIGINT PRIMARY KEY AUTO_INCREMENT,
  course_id      BIGINT       NOT NULL,
  class_id       BIGINT       NOT NULL,
  course_class_id BIGINT,
  lesson_no      INT          NOT NULL COMMENT '第几课时',
  title          VARCHAR(150) NOT NULL,
  plan_date      DATE,
  duration       INT          NOT NULL DEFAULT 45 COMMENT '分钟',
  objective      VARCHAR(500),
  status         TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未开始 1 已完成',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_course_class_no (course_id, class_id, lesson_no)
) COMMENT '课时计划';

-- ============================ 五、内容域（5 张） ============================
CREATE TABLE work (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id   BIGINT       NOT NULL,
  course_id    BIGINT       NOT NULL,
  lesson_id    BIGINT,
  title        VARCHAR(150) NOT NULL,
  work_type    TINYINT      NOT NULL DEFAULT 1 COMMENT '1 图片 2 视频',
  cover        VARCHAR(255),
  description  TEXT         COMMENT '创作说明',
  status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待审核 1 通过 2 驳回',
  score        INT          NOT NULL DEFAULT 0,
  points       INT          NOT NULL DEFAULT 0 COMMENT '本次作品获得积分',
  audit_remark VARCHAR(500),
  audited_by   BIGINT,
  audited_at   DATETIME,
  submit_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  like_count   INT          NOT NULL DEFAULT 0,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  KEY idx_student (student_id),
  KEY idx_course_status (course_id, status)
) COMMENT '学生作品（档案袋条目）';

CREATE TABLE work_media (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id     BIGINT       NOT NULL,
  media_type  TINYINT      NOT NULL COMMENT '1 图片 2 视频',
  media_url   VARCHAR(500) NOT NULL,
  thumb_url   VARCHAR(500),
  file_size   BIGINT,
  duration    INT          COMMENT '视频时长（秒）',
  sort        INT          NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_work (work_id)
) COMMENT '作品媒体文件（对象存储）';

CREATE TABLE work_audit (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id      BIGINT       NOT NULL,
  auditor_id   BIGINT       NOT NULL,
  result       TINYINT      NOT NULL COMMENT '1 通过 2 驳回',
  remark       VARCHAR(500),
  level        VARCHAR(2),
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_work (work_id)
) COMMENT '作品审核记录';

CREATE TABLE teacher_comment (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id     BIGINT       NOT NULL,
  student_id  BIGINT       NOT NULL,
  teacher_id  BIGINT       NOT NULL,
  level       VARCHAR(2)   NOT NULL DEFAULT 'B' COMMENT 'A 优秀 B 良好 C 合格',
  content     VARCHAR(1000) NOT NULL,
  score       INT          NOT NULL DEFAULT 0 COMMENT '本次点评发放积分',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  KEY idx_work (work_id),
  KEY idx_student (student_id)
) COMMENT '教师点评';

CREATE TABLE comment_template (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT,
  template_name   VARCHAR(80)  NOT NULL,
  level           VARCHAR(2)   NOT NULL DEFAULT 'B',
  course_category VARCHAR(30),
  content         VARCHAR(1000) NOT NULL,
  use_count       INT          NOT NULL DEFAULT 0,
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted         TINYINT      NOT NULL DEFAULT 0
) COMMENT '点评模板';

-- ============================ 六、激励域（5 张） ============================
CREATE TABLE point_account (
  id         BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  balance    INT    NOT NULL DEFAULT 0,
  total_gain INT    NOT NULL DEFAULT 0,
  total_use  INT    NOT NULL DEFAULT 0,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_student (student_id)
) COMMENT '积分账户';

CREATE TABLE point_log (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id  BIGINT       NOT NULL,
  change      INT          NOT NULL COMMENT '正数增加，负数扣减',
  balance     INT          NOT NULL,
  biz_type    VARCHAR(30)  NOT NULL COMMENT 'WORK_APPROVED / COMMENT_A / EXCHANGE',
  reason      VARCHAR(255),
  ref_id      BIGINT       COMMENT '关联业务 ID',
  operator    VARCHAR(50)  NOT NULL DEFAULT '系统',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_student_time (student_id, create_time)
) COMMENT '积分流水';

CREATE TABLE prize (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  prize_name  VARCHAR(100) NOT NULL,
  points      INT          NOT NULL,
  stock       INT          NOT NULL DEFAULT 0,
  sold        INT          NOT NULL DEFAULT 0,
  image       VARCHAR(255),
  status      TINYINT      NOT NULL DEFAULT 1,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0
) COMMENT '积分奖品';

CREATE TABLE exchange_order (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no    VARCHAR(40)  NOT NULL,
  student_id  BIGINT       NOT NULL,
  prize_id    BIGINT       NOT NULL,
  points      INT          NOT NULL,
  pickup_id   BIGINT,
  status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待审核 1 待领取 2 已领取 3 驳回',
  remark      VARCHAR(255),
  handled_at  DATETIME,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_student (student_id)
) COMMENT '兑换订单';

CREATE TABLE pickup_location (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  location_name VARCHAR(100) NOT NULL,
  address     VARCHAR(255),
  contact     VARCHAR(50),
  phone       VARCHAR(30),
  status      TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '领取点';

-- ============================ 七、辅助域（5 张） ============================
CREATE TABLE notification (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  receiver_id BIGINT       NOT NULL,
  title       VARCHAR(150) NOT NULL,
  content     VARCHAR(1000),
  biz_type    VARCHAR(30),
  biz_id      BIGINT,
  is_read     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_receiver (receiver_id, is_read)
) COMMENT '站内通知';

CREATE TABLE sms_code (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  phone       VARCHAR(20) NOT NULL,
  code        VARCHAR(10) NOT NULL,
  scene       VARCHAR(30) NOT NULL,
  expire_time DATETIME    NOT NULL,
  used        TINYINT     NOT NULL DEFAULT 0,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_phone (phone)
) COMMENT '短信验证码';

CREATE TABLE download_log (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT,
  file_name   VARCHAR(200),
  file_type   VARCHAR(30),
  ip          VARCHAR(64),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '导出下载记录';

CREATE TABLE risk_log (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT,
  risk_type   VARCHAR(50),
  content     VARCHAR(1000),
  ip          VARCHAR(64),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '风险行为日志';

CREATE TABLE job_run (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  job_name    VARCHAR(100) NOT NULL,
  status      TINYINT      NOT NULL DEFAULT 1,
  start_time  DATETIME,
  end_time    DATETIME,
  message     VARCHAR(500),
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '定时任务执行记录';

-- =====================================================================
-- 初始化数据
-- =====================================================================
INSERT INTO school (id, school_name, school_code, address) VALUES
 (1, '阳光第一小学', 'SCH001', '广州市天河区阳光路 18 号'),
 (2, '实验初级中学', 'SCH002', '广州市越秀区育才路 66 号');

-- 密码统一 123456（MD5）
INSERT INTO sys_user (id, username, password, real_name, phone, school_id, status) VALUES
 (1, 'admin',    'e10adc3949ba59abbe56e057f20f883e', '系统管理员', '13800000001', NULL, 1),
 (2, 'jiaowu',   'e10adc3949ba59abbe56e057f20f883e', '林教务',     '13800000002', 1, 1),
 (3, 'teacher01','e10adc3949ba59abbe56e057f20f883e', '张倩',       '13800002211', 1, 1),
 (4, 'teacher02','e10adc3949ba59abbe56e057f20f883e', '刘思远',     '13500007788', 2, 1),
 (5, 'parent01', 'e10adc3949ba59abbe56e057f20f883e', '陈先生',     '13700006688', 1, 1);

INSERT INTO sys_role (id, role_name, role_code, description, data_scope) VALUES
 (1, '超级管理员', 'admin',    '拥有全部菜单与数据权限', 1),
 (2, '教务管理员', 'academic', '负责学籍、教务、统计',     2),
 (3, '教师',       'teacher',  '仅可见本人任教班级数据',   3),
 (4, '内容审核员', 'auditor',  '负责作品审核与点评复核',   2),
 (5, '家长',       'parent',   '移动端查看孩子成长',       4);

INSERT INTO sys_user_role (user_id, role_id) VALUES (1,1),(2,2),(3,3),(4,3),(5,5);

INSERT INTO sys_permission (id, parent_id, perm_name, perm_code, perm_type, path, icon, sort) VALUES
 (1, 0, '系统管理', 'system', 1, '/system', 'Setting', 90),
 (2, 1, '用户管理', 'system:user:list', 1, '/system?tab=users', 'User', 91),
 (3, 1, '角色权限', 'system:role:list', 1, '/system?tab=roles', 'Lock', 92),
 (4, 1, '数据字典', 'system:dict:list', 1, '/system?tab=dicts', 'Files', 93),
 (5, 1, '操作日志', 'system:log:list', 1, '/system?tab=logs', 'Document', 94),
 (10, 0, '学籍管理', 'student', 1, '/students', 'School', 10),
 (11, 10, '学生管理', 'student:list', 1, '/students', 'User', 11),
 (12, 10, '班级管理', 'class:list', 1, '/classes', 'Collection', 12),
 (13, 10, '批量导入', 'student:import', 2, NULL, NULL, 13),
 (14, 10, '调班', 'student:transfer', 2, NULL, NULL, 14),
 (20, 0, '教务管理', 'academic', 1, '/courses', 'Reading', 20),
 (21, 20, '课程管理', 'course:list', 1, '/courses', 'Notebook', 21),
 (22, 20, '课时计划', 'lesson:list', 1, '/courses?drawer=lesson', 'Calendar', 22),
 (23, 20, '教师管理', 'teacher:list', 1, '/teachers', 'Avatar', 23),
 (30, 0, '内容管理', 'content', 1, '/works', 'Picture', 30),
 (31, 30, '作品审核', 'work:audit', 1, '/works', 'Finished', 31),
 (32, 30, '作品点评', 'comment:list', 1, '/comments', 'ChatDotRound', 32),
 (33, 30, '点评模板', 'template:list', 1, '/comments?tab=templates', 'Memo', 33),
 (40, 0, '激励管理', 'reward', 1, '/points', 'Medal', 40),
 (41, 40, '积分规则', 'point:rule', 1, '/points?tab=rules', 'Coin', 41),
 (42, 40, '奖品管理', 'prize:list', 1, '/rewards?tab=prizes', 'Present', 42),
 (43, 40, '兑换订单', 'order:audit', 1, '/rewards?tab=orders', 'Tickets', 43),
 (50, 0, '数据统计', 'stat', 1, '/stats', 'TrendCharts', 50),
 (51, 50, '统计报表', 'stat:view', 1, '/stats', 'DataLine', 51),
 (52, 50, '数据导出', 'stat:export', 2, NULL, NULL, 52);

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission;
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
 (2,10),(2,11),(2,12),(2,13),(2,14),(2,20),(2,21),(2,22),(2,23),(2,30),(2,31),(2,32),(2,33),(2,50),(2,51),(2,52),
 (3,11),(3,20),(3,21),(3,22),(3,30),(3,31),(3,32),
 (4,30),(4,31),(4,32),(4,33);

INSERT INTO sys_dict (id, dict_code, dict_name) VALUES
 (1,'course_category','课程类别'),(2,'work_type','作品类型'),
 (3,'audit_status','审核状态'),(4,'comment_level','点评等级'),(5,'order_status','兑换状态');

INSERT INTO sys_dict_item (dict_id, item_label, item_value, sort) VALUES
 (1,'科技素养','tech',1),(1,'艺术审美','art',2),(1,'体育健康','sport',3),(1,'人文阅读','read',4),
 (2,'图片','1',1),(2,'视频','2',2),
 (3,'待审核','0',1),(3,'已通过','1',2),(3,'已驳回','2',3),
 (4,'A · 优秀','A',1),(4,'B · 良好','B',2),(4,'C · 合格','C',3),
 (5,'待审核','0',1),(5,'待通过','1',2),(5,'已领取','2',3),(5,'已驳回','3',4);

INSERT INTO school_class (id, school_id, grade, class_name, head_teacher_id, room) VALUES
 (1,1,'三年级','三年级1班',1,'A201'),(2,1,'三年级','三年级2班',1,'A202'),
 (3,1,'四年级','四年级1班',1,'B301'),(4,1,'五年级','五年级3班',1,'B405'),
 (5,2,'初一','初一2班',4,'C102'),(6,2,'初一','初一5班',4,'C105');

INSERT INTO course (id, course_code, course_name, category, teacher_id, total_lesson, term, intro) VALUES
 (1,'C2024001','创意编程 · Scratch','tech',4,16,'2024-2025 学年第一学期','以 Scratch 图形化编程完成动画、游戏与交互作品'),
 (2,'C2024002','少儿机器人','tech',4,16,'2024-2025 学年第一学期','机械搭建与传感器巡线，完成智能小车项目'),
 (3,'C2024003','硬笔书法','art',3,16,'2024-2025 学年第一学期','基本笔画到间架结构，结合碑帖临写'),
 (4,'C2024004','校园足球','sport',3,16,'2024-2025 学年第一学期','游戏化训练，掌握传接球与小组配合'),
 (5,'C2024005','童声合唱','art',3,16,'2024-2025 学年第一学期','气息、音准与多声部配合训练'),
 (6,'C2024006','科学小实验','tech',4,16,'2024-2025 学年第一学期','16 个安全小实验，形成实验报告作品');

INSERT INTO course_class (course_id, class_id, teacher_id, lesson_total, finished, weekday, time_range, start_date, end_date) VALUES
 (1,3,4,16,6,'周三','16:30-17:15','2024-09-09','2025-01-10'),
 (1,4,4,16,6,'周四','16:30-17:15','2024-09-09','2025-01-10'),
 (2,5,4,16,5,'周二','15:40-16:25','2024-09-09','2025-01-10'),
 (3,1,3,16,7,'周一','15:40-16:25','2024-09-09','2025-01-10'),
 (3,2,3,16,7,'周二','15:40-16:25','2024-09-09','2025-01-10'),
 (4,3,3,16,4,'周五','16:30-17:15','2024-09-09','2025-01-10'),
 (5,2,3,16,6,'周四','15:40-16:25','2024-09-09','2025-01-10'),
 (6,1,4,16,6,'周五','15:40-16:25','2024-09-09','2025-01-10');

INSERT INTO prize (prize_name, points, stock, sold) VALUES
 ('精美文具套装',120,20,6),('科普图书一册',200,15,4),('定制帆布袋',260,8,3),
 ('课后服务体验券',300,10,1),('荣誉证书 + 徽章',150,30,9),('运动水杯',220,0,12);

INSERT INTO pickup_location (location_name, address, contact, phone) VALUES
 ('少先队活动室','阳光第一小学 教学楼 A 座 101','张老师','020-8888****'),
 ('图书馆一楼服务台','阳光第一小学 图书馆 1F','李老师','020-8888****'),
 ('体育馆器材室','实验初级中学 体育馆 B1','陈老师','020-6666****');

INSERT INTO sys_config (config_key, config_value, remark) VALUES
 ('point.work.approved','10','作品审核通过积分'),
 ('point.comment.A','15','点评 A 级积分'),
 ('point.comment.B','10','点评 B 级积分'),
 ('point.comment.C','5','点评 C 级积分'),
 ('storage.type','oss','对象存储类型');

-- =====================================================================
-- 联调种子数据（学生 / 家长绑定 / 课时 / 作品 / 点评 / 积分 / 兑换）
-- =====================================================================
INSERT INTO student (id, student_no, student_name, gender, class_id, school_id, guardian, guardian_phone, bind_status, points) VALUES
 (1,'20241001','陈子涵','女',1,1,'陈先生','13800001111',1,120),
 (2,'20241002','林子涵','男',1,1,'林女士','13800002222',0,95),
 (3,'20241003','王雨欣','女',1,1,'王先生','13800003333',0,60),
 (4,'20241004','李泽宇','男',1,1,'李女士','13800004444',0,30),
 (5,'20241005','赵一诺','女',2,1,'赵先生','13800005555',0,150),
 (6,'20241006','周思彤','女',2,1,'周女士','13800006666',0,80),
 (7,'20241007','吴梓豪','男',2,1,'吴先生','13800007777',0,45),
 (8,'20241008','郑欣怡','女',2,1,'郑女士','13800008888',0,20),
 (9,'20241009','黄俊杰','男',3,1,'黄先生','13800009999',0,110),
 (10,'20241010','刘雅静','女',3,1,'刘女士','13800001010',0,70),
 (11,'20241011','徐浩然','男',3,1,'徐先生','13800001111',0,35),
 (12,'20241012','孙梦琪','女',4,1,'孙女士','13800001212',0,55);

UPDATE school_class SET student_count = 4 WHERE id IN (1,2);
UPDATE school_class SET student_count = 3 WHERE id = 3;
UPDATE school_class SET student_count = 1 WHERE id = 4;

INSERT INTO user_student_relation (user_id, student_id, relation, is_default) VALUES (5, 1, '父亲', 1);

INSERT INTO lesson (course_id, class_id, lesson_no, title, plan_date, duration, objective, status) VALUES
 (3,1,1,'横与竖的起收笔','2024-09-09',45,'掌握横竖笔画运笔节奏',1),
 (3,1,2,'撇与捺的舒展','2024-09-16',45,'体会撇捺的伸展与收锋',1),
 (3,1,3,'点的呼应','2024-09-23',45,'理解点画之间的呼应关系',1),
 (3,1,4,'提与钩的转折','2024-09-30',45,'掌握提钩转折力度',1),
 (3,1,5,'偏旁部首（一）','2024-10-14',45,'书写单人旁、三点水',1),
 (3,1,6,'偏旁部首（二）','2024-10-21',45,'书写宝盖头、走之底',1),
 (3,1,7,'间架结构入门','2024-10-28',45,'把握左右结构与重心',1),
 (3,1,8,'作品临写《静夜思》','2024-11-04',45,'完成整幅硬笔作品',0),
 (6,1,1,'会跳舞的葡萄干','2024-09-13',45,'观察气泡浮力现象',1),
 (6,1,2,'自制火山喷发','2024-09-20',45,'理解酸碱反应产生气体',1),
 (6,1,3,'水的表面张力','2024-09-27',45,'用硬币滴水观察张力',1),
 (6,1,4,'彩虹牛奶','2024-10-11',45,'观察洗涤剂对表面张力的影响',1),
 (6,1,5,'纸桥承重','2024-10-18',45,'探索结构强度与形状关系',1),
 (6,1,6,'空气占据空间','2024-10-25',45,'用杯子与水验证空气存在',1),
 (6,1,7,'静电小实验','2024-11-01',45,'观察摩擦起电现象',0),
 (6,1,8,'实验报告撰写','2024-11-08',45,'整理实验记录并形成报告',0),
 (1,3,1,'Scratch 认识舞台与角色','2024-09-11',45,'熟悉编辑区与角色属性',1),
 (1,3,2,'角色移动与坐标','2024-09-18',45,'使用坐标控制角色移动',1),
 (1,3,3,'事件与循环','2024-09-25',45,'用重复执行实现动画',1),
 (1,3,4,'条件判断','2024-10-09',45,'实现碰到边缘反弹',1),
 (1,3,5,'变量与计分','2024-10-16',45,'用变量记录得分',1),
 (1,3,6,'综合项目：小猫赛跑','2024-10-23',45,'完成可交互小游戏',1),
 (1,3,7,'作品打磨与分享','2024-10-30',45,'优化界面与操作体验',0),
 (1,3,8,'项目展示与互评','2024-11-06',45,'展示作品并接受点评',0);

INSERT INTO work (id, student_id, course_id, lesson_id, title, work_type, cover, description, status, score, points, audit_remark, audited_by, audited_at, submit_time, like_count) VALUES
 (1,1,3,8,'硬笔书法《静夜思》',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=child%20hard%20pen%20calligraphy%20homework%20on%20wooden%20desk&image_size=landscape_4_3','采用田字格书写，注意了字距与行距。',1,92,10,'笔画规范，结构匀称',3,'2024-11-05 10:20:00','2024-11-04 17:30:00',8),
 (2,2,3,7,'楷书基本笔画练习',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=calligraphy%20practice%20sheet%20with%20basic%20strokes&image_size=landscape_4_3','练习横竖撇捺四种基本笔画。',0,0,0,NULL,NULL,NULL,'2024-11-06 16:10:00',0),
 (3,3,6,3,'自制火山喷发实验',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=volcano%20science%20experiment%20for%20kids%20with%20baking%20soda&image_size=landscape_4_3','用小苏打与白醋模拟火山喷发，记录了反应过程。',1,88,10,'实验记录完整，现象描述准确',4,'2024-10-12 09:40:00','2024-10-11 18:05:00',5),
 (4,4,3,6,'行书入门临帖',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=blurred%20calligraphy%20photo%20on%20desk&image_size=landscape_4_3','临写《兰亭序》选段。',2,0,0,'照片模糊，请重新拍摄后提交',3,'2024-10-29 11:00:00','2024-10-28 17:20:00',0),
 (5,5,5,6,'童声合唱《童年》排练片段',2,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=children%20choir%20rehearsal%20in%20music%20classroom&image_size=landscape_4_3','二声部合唱排练，注意气息与音准。',0,0,0,NULL,NULL,NULL,'2024-11-07 15:45:00',0),
 (6,6,5,5,'合唱声部练习记录',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=music%20score%20with%20pencil%20marks%20on%20stand&image_size=landscape_4_3','记录低声部旋律与换气位置。',1,85,10,'记录清晰，标注规范',3,'2024-10-24 10:00:00','2024-10-23 16:30:00',3),
 (7,9,1,6,'Scratch 小猫赛跑游戏',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=scratch%20programming%20cat%20game%20on%20laptop%20screen&image_size=landscape_4_3','用变量记录得分，设置多个障碍物。',1,95,10,'交互完整，逻辑清晰',4,'2024-10-24 09:30:00','2024-10-23 19:10:00',12),
 (8,10,1,7,'小猫赛跑作品优化',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=colorful%20scratch%20game%20interface%20on%20screen&image_size=landscape_4_3','增加了背景音乐与计分动画。',0,0,0,NULL,NULL,NULL,'2024-11-08 18:20:00',0),
 (9,11,1,5,'变量计分练习',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=blurry%20photo%20of%20computer%20screen%20with%20code&image_size=landscape_4_3','完成变量计分模块。',2,0,0,'提交内容与课程无关，请重新提交',4,'2024-10-17 10:15:00','2024-10-16 17:50:00',0),
 (10,1,6,2,'水的表面张力实验记录',1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=water%20drops%20on%20a%20coin%20science%20experiment&image_size=landscape_4_3','用硬币滴水，最多滴了 26 滴。',1,90,10,'观察细致，数据记录完整',4,'2024-09-28 10:05:00','2024-09-27 18:40:00',6);

INSERT INTO work_media (work_id, media_type, media_url, thumb_url, sort) VALUES
 (1,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=child%20hard%20pen%20calligraphy%20homework%20on%20wooden%20desk&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=child%20hard%20pen%20calligraphy%20homework%20on%20wooden%20desk&image_size=landscape_4_3',1),
 (2,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=calligraphy%20practice%20sheet%20with%20basic%20strokes&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=calligraphy%20practice%20sheet%20with%20basic%20strokes&image_size=landscape_4_3',1),
 (3,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=volcano%20science%20experiment%20for%20kids%20with%20baking%20soda&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=volcano%20science%20experiment%20for%20kids%20with%20baking%20soda&image_size=landscape_4_3',1),
 (4,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=blurred%20calligraphy%20photo%20on%20desk&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=blurred%20calligraphy%20photo%20on%20desk&image_size=landscape_4_3',1),
 (5,2,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=children%20choir%20rehearsal%20in%20music%20classroom&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=children%20choir%20rehearsal%20in%20music%20classroom&image_size=landscape_4_3',1),
 (6,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=music%20score%20with%20pencil%20marks%20on%20stand&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=music%20score%20with%20pencil%20marks%20on%20stand&image_size=landscape_4_3',1),
 (7,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=scratch%20programming%20cat%20game%20on%20laptop%20screen&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=scratch%20programming%20cat%20game%20on%20laptop%20screen&image_size=landscape_4_3',1),
 (8,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=colorful%20scratch%20game%20interface%20on%20screen&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=colorful%20scratch%20game%20interface%20on%20screen&image_size=landscape_4_3',1),
 (9,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=blurry%20photo%20of%20computer%20screen%20with%20code&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=blurry%20photo%20of%20computer%20screen%20with%20code&image_size=landscape_4_3',1),
 (10,1,'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=water%20drops%20on%20a%20coin%20science%20experiment&image_size=landscape_4_3','https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=water%20drops%20on%20a%20coin%20science%20experiment&image_size=landscape_4_3',1);

INSERT INTO work_audit (work_id, auditor_id, result, remark, level, create_time) VALUES
 (1,3,1,'笔画规范，结构匀称','A','2024-11-05 10:20:00'),
 (3,4,1,'实验记录完整，现象描述准确','B','2024-10-12 09:40:00'),
 (4,3,2,'照片模糊，请重新拍摄后提交',NULL,'2024-10-29 11:00:00'),
 (6,3,1,'记录清晰，标注规范','B','2024-10-24 10:00:00'),
 (7,4,1,'交互完整，逻辑清晰','A','2024-10-24 09:30:00'),
 (9,4,2,'提交内容与课程无关，请重新提交',NULL,'2024-10-17 10:15:00'),
 (10,4,1,'观察细致，数据记录完整','A','2024-09-28 10:05:00');

INSERT INTO teacher_comment (work_id, student_id, teacher_id, level, content, score, create_time) VALUES
 (1,1,3,'A','字形结构把握得很好，横画平稳、竖画挺拔。建议下一幅注意落款位置。',15,'2024-11-05 10:30:00'),
 (3,3,4,'B','实验步骤记录完整，如果能补充反应原理的说明就更棒了。',10,'2024-10-12 09:50:00'),
 (6,6,3,'B','声部记录准确，换气位置标注清楚，继续保持。',10,'2024-10-24 10:10:00'),
 (7,9,4,'A','游戏逻辑完整，变量使用规范，碰撞检测处理得很巧妙。',15,'2024-10-24 09:40:00'),
 (10,1,4,'A','观察非常细致，26 滴的数据很有说服力，实验报告格式规范。',15,'2024-09-28 10:15:00');

INSERT INTO point_account (student_id, balance, total_gain, total_use) VALUES
 (1,120,150,30),(2,95,95,0),(3,60,60,0),(4,30,40,10),(5,150,150,0),(6,80,80,0),
 (7,45,45,0),(8,20,20,0),(9,110,110,0),(10,70,70,0),(11,35,35,0),(12,55,55,0);

INSERT INTO point_log (student_id, change, balance, biz_type, reason, ref_id, operator, create_time) VALUES
 (1,10,50,'WORK_APPROVED','作品《硬笔书法〈静夜思〉》审核通过',1,'系统','2024-11-05 10:20:00'),
 (1,15,65,'COMMENT_A','教师点评 A 级奖励',1,'张倩','2024-11-05 10:30:00'),
 (1,10,75,'WORK_APPROVED','作品《水的表面张力实验记录》审核通过',10,'系统','2024-09-28 10:05:00'),
 (1,-30,45,'EXCHANGE','兑换《精美文具套装》',1,'系统','2024-11-10 14:00:00'),
 (1,75,120,'MANUAL_ADD','学期成长积分补录',NULL,'系统管理员','2024-11-15 09:00:00'),
 (9,10,60,'WORK_APPROVED','作品《Scratch 小猫赛跑游戏》审核通过',7,'系统','2024-10-24 09:30:00'),
 (9,15,75,'COMMENT_A','教师点评 A 级奖励',7,'刘思远','2024-10-24 09:40:00'),
 (9,35,110,'MANUAL_ADD','校级科技节获奖加分',NULL,'系统管理员','2024-10-30 16:00:00'),
 (3,10,60,'WORK_APPROVED','作品《自制火山喷发实验》审核通过',3,'系统','2024-10-12 09:40:00');

INSERT INTO exchange_order (order_no, student_id, prize_id, points, pickup_id, status, remark, handled_at, create_time) VALUES
 ('EX20241110001',1,1,120,1,1,'审核通过，请到少先队活动室领取','2024-11-10 15:00:00','2024-11-10 14:00:00'),
 ('EX20241112002',5,5,150,2,2,'已领取','2024-11-12 10:30:00','2024-11-12 09:00:00'),
 ('EX20241113003',9,2,200,3,0,NULL,NULL,'2024-11-13 11:20:00');
