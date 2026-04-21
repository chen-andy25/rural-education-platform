USE rural_education_platform;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE resource_shares;
TRUNCATE TABLE learning_progress;
TRUNCATE TABLE ai_recommendations;
TRUNCATE TABLE psychological_assessments;
TRUNCATE TABLE messages;
TRUNCATE TABLE teacher_student_matches;
TRUNCATE TABLE teaching_resources;
TRUNCATE TABLE students;
TRUNCATE TABLE parents;
TRUNCATE TABLE teachers;
TRUNCATE TABLE auth_refresh_tokens;
TRUNCATE TABLE system_settings;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

SET @pwd_hash = '$2b$10$.A3slZw/0suPK0zoxdTpSO8Vk0qseqeq99QOZSQLWCQMwLrUd4L0e';

INSERT INTO users (
  id, username, password_hash, role, name, phone, email, gender, birth_date, address, is_enabled
) VALUES
  (1,  'admin1',   @pwd_hash, 'admin',   '系统管理员', '13800000001', 'admin1@example.com',   'other',  '1990-01-01', '平台运营中心',     1),
  (2,  'teacher1', @pwd_hash, 'teacher', '李老师',     '13800000002', 'teacher1@example.com', 'female', '1988-04-16', '南山镇中心学校',   1),
  (3,  'student1', @pwd_hash, 'student', '张小明',     '13800000003', 'student1@example.com', 'male',   '2012-06-20', '南山村一组',       1),
  (4,  'parent1',  @pwd_hash, 'parent',  '王家长',     '13800000004', 'parent1@example.com',  'male',   '1982-09-11', '南山村一组',       1),
  (5,  'teacher2', @pwd_hash, 'teacher', '周老师',     '13800000005', 'teacher2@example.com', 'male',   '1985-11-28', '长河镇第二中学',   1),
  (6,  'teacher3', @pwd_hash, 'teacher', '陈老师',     '13800000006', 'teacher3@example.com', 'female', '1991-03-03', '东岭乡初级中学',   1),
  (7,  'student2', @pwd_hash, 'student', '刘小雨',     '13800000007', 'student2@example.com', 'female', '2011-10-05', '南山村二组',       1),
  (8,  'student3', @pwd_hash, 'student', '赵晨阳',     '13800000008', 'student3@example.com', 'male',   '2010-08-15', '长河镇新街',       1),
  (9,  'student4', @pwd_hash, 'student', '孙可欣',     '13800000009', 'student4@example.com', 'female', '2012-12-22', '东岭乡中心村',     1),
  (10, 'parent2',  @pwd_hash, 'parent',  '刘家长',     '13800000010', 'parent2@example.com',  'female', '1984-05-19', '南山村二组',       1),
  (11, 'parent3',  @pwd_hash, 'parent',  '孙家长',     '13800000011', 'parent3@example.com',  'female', '1980-02-08', '东岭乡中心村',     1),
  (12, 'teacher4', @pwd_hash, 'teacher', '黄老师',     '13800000012', 'teacher4@example.com', 'male',   '1987-07-30', '长河镇第三中学',   1),
  (13, 'student5', @pwd_hash, 'student', '何宇航',     '13800000013', 'student5@example.com', 'male',   '2011-01-17', '长河镇北街',       1),
  (14, 'student6', @pwd_hash, 'student', '吴欣怡',     '13800000014', 'student6@example.com', 'female', '2010-03-25', '长河镇西街',       0),
  (15, 'admin2',   @pwd_hash, 'admin',   '内容管理员', '13800000015', 'admin2@example.com',   'other',  '1993-10-09', '平台运营中心',     1);

INSERT INTO teachers (
  id, user_id, subject, education, experience, specialties, availability, introduction, rating
) VALUES
  (1, 2,  '数学', '本科', '6年', '初中数学, 学习规划',     '周末+工作日晚间', '擅长基础夯实与题型拆解，重视反馈闭环。', 4.8),
  (2, 5,  '英语', '硕士', '8年', '词汇训练, 口语提升',     '工作日晚间',     '长期服务乡村学生，注重可执行学习计划。', 4.7),
  (3, 6,  '语文', '本科', '5年', '阅读理解, 写作指导',     '周末',           '强调阅读方法与表达能力，关注心理状态。', 4.6),
  (4, 12, '物理', '本科', '7年', '实验思维, 物理建模',     '周末+寒暑假',    '善于将抽象概念转化为生活案例。',         4.9);

INSERT INTO parents (id, user_id, occupation, relationship) VALUES
  (1, 4,  '务农',     '父亲'),
  (2, 10, '个体经营', '母亲'),
  (3, 11, '乡镇职工', '母亲');

INSERT INTO students (
  id, user_id, age, grade, school, learning_needs, psychological_status, guardian_id
) VALUES
  (1, 3,  13, '初一', '南山中学',     '数学应用题与英语阅读薄弱，需要稳定辅导节奏。',      '良好', 1),
  (2, 7,  14, '初二', '南山中学',     '词汇与听力基础不足，希望提升英语综合能力。',          '良好', 1),
  (3, 8,  15, '初三', '长河镇中学',   '语文作文与文言文理解较弱，备考压力较大。',            '一般', 2),
  (4, 9,  13, '初一', '东岭中学',     '需要建立数学学习习惯，提升课堂参与度。',              '良好', 3),
  (5, 13, 14, '初二', '长河镇中学',   '物理概念掌握不稳，实验题失分较多。',                  '良好', NULL),
  (6, 14, 15, '初三', '长河镇中学',   '英语写作与理科综合需提升，近期情绪波动明显。',        '需关注', 2);

INSERT INTO teacher_student_matches (
  id, teacher_id, student_id, requester_type, status, request_message,
  student_confirm, parent_confirm, teacher_confirm, created_at, updated_at
) VALUES
  (1001, 1, 1, 'student', 'pending_parent', '希望与李老师建立长期数学辅导关系。',      1, 0, 1, '2026-03-28 10:30:00', '2026-04-02 09:10:00'),
  (1002, 2, 2, 'teacher', 'matched',        '建议每周两次英语专项训练，逐步提升听说读写。', 1, 1, 1, '2026-03-20 15:00:00', '2026-03-24 18:20:00'),
  (1003, 3, 3, 'teacher', 'pending',        '先进行一周阅读与写作诊断，再制定复习计划。',    0, 0, 1, '2026-04-03 11:40:00', '2026-04-03 11:40:00'),
  (1004, 1, 4, 'student', 'rejected',       '希望加强基础题训练并跟进作业。',                1, 1, 0, '2026-03-12 09:05:00', '2026-03-14 20:10:00'),
  (1005, 4, 5, 'teacher', 'pending_parent', '可从物理实验与错题复盘切入，建立模型思维。',    1, 0, 1, '2026-04-01 17:25:00', '2026-04-05 08:00:00'),
  (1006, 2, 6, 'student', 'matched',        '英语写作希望获得系统辅导。',                    1, 1, 1, '2026-03-10 13:15:00', '2026-03-18 19:30:00');

INSERT INTO messages (
  id, sender_id, receiver_id, message, type, status, created_at
) VALUES
  (20001, 2, 3,  '小明，今天的分数加减练习做得不错，继续保持。',        'text', 'read', '2026-04-01 19:10:00'),
  (20002, 3, 2,  '谢谢老师，我把错题整理到笔记里了。',                  'text', 'read', '2026-04-01 19:16:00'),
  (20003, 2, 3,  '周三晚我们再过一遍应用题。',                          'text', 'read', '2026-04-01 19:18:00'),
  (20004, 2, 3,  '明天记得把上周测试卷带上来。',                        'text', 'sent', '2026-04-06 20:05:00'),
  (20005, 4, 2,  '李老师，孩子最近作业完成情况怎么样？',                'text', 'read', '2026-04-02 21:00:00'),
  (20006, 2, 4,  '整体稳定，应用题正确率有提升。',                      'text', 'read', '2026-04-02 21:08:00'),
  (20007, 2, 4,  '建议每天固定30分钟复盘错题。',                        'text', 'sent', '2026-04-06 21:20:00'),
  (20008, 5, 7,  '小雨，本周词汇清单已发给你，先背前20个。',            'text', 'read', '2026-04-03 18:30:00'),
  (20009, 7, 5,  '收到，我明天晚自习前先完成。',                        'text', 'read', '2026-04-03 18:35:00'),
  (20010, 5, 7,  '很好，周末进行一次听力小测。',                        'text', 'sent', '2026-04-06 09:30:00'),
  (20011, 6, 8,  '晨阳，作文结构先按“总分总”练三篇。',                  'text', 'read', '2026-04-04 14:10:00'),
  (20012, 8, 6,  '明白了老师，我今晚先写第一篇。',                      'text', 'read', '2026-04-04 14:12:00'),
  (20013, 10, 6, '陈老师，孩子最近备考焦虑，想约个沟通时间。',          'text', 'sent', '2026-04-06 22:05:00'),
  (20014, 1, 2,  '请关注本周家校沟通完成率，并在周报里说明。',          'system', 'read', '2026-04-05 09:00:00'),
  (20015, 1, 5,  '平台将于周末进行资源分类优化，请提前整理资料。',      'system', 'read', '2026-04-05 09:10:00'),
  (20016, 12, 13,'宇航，你的实验报告图片可以重新上传高清版。',          'text', 'read', '2026-04-05 20:20:00'),
  (20017, 13, 12,'好的老师，我今晚重新拍照上传。',                      'text', 'read', '2026-04-05 20:25:00'),
  (20018, 11, 12,'黄老师，孩子物理成绩回升明显，感谢辅导。',            'text', 'sent', '2026-04-06 19:45:00');

INSERT INTO teaching_resources (
  id, teacher_id, title, type, category, file_path, file_size, created_at
) VALUES
  (3001, 1, '初一数学：分数与比例强化练习',   '课件', '数学', 'uploads/seed_math_ratio_lesson.txt',         2048, '2026-03-18 10:00:00'),
  (3002, 2, '初二英语：高频词汇周计划',       '教案', '英语', 'uploads/seed_english_vocab_plan.txt',        1536, '2026-03-22 16:20:00'),
  (3003, 3, '初三语文：作文提分模板',         '文档', '语文', 'uploads/seed_chinese_writing_template.txt',  1890, '2026-03-26 14:10:00'),
  (3004, 4, '初二物理：力学入门例题',         '习题', '物理', 'uploads/seed_physics_force_practice.txt',    1720, '2026-03-30 11:40:00'),
  (3005, 1, '函数基础错题精讲',               '视频', '数学', 'uploads/seed_math_function_video_notes.txt', 2110, '2026-04-02 09:25:00'),
  (3006, 2, '听力训练：校园场景对话',         '课件', '英语', 'uploads/seed_english_listening_scene.txt',   1660, '2026-04-04 13:55:00');

INSERT INTO psychological_assessments (
  id, student_id, assessor_id, score, comments, recommendations, assessment_date, created_at, updated_at
) VALUES
  (4001, 1, 2, 86.50, '课堂参与积极，能主动反馈问题。',              '保持规律作息，每周进行一次学习复盘。',         '2026-03-25', '2026-03-25 19:30:00', '2026-03-25 19:30:00'),
  (4002, 2, 5, 82.00, '学习动力稳定，但考试前紧张明显。',            '考前进行呼吸训练，并缩短临时加练时长。',         '2026-03-27', '2026-03-27 20:10:00', '2026-03-27 20:10:00'),
  (4003, 3, 6, 74.00, '备考压力偏高，情绪波动较大。',                '建议家长与教师联合建立阶段性目标。',             '2026-04-01', '2026-04-01 18:45:00', '2026-04-01 18:45:00'),
  (4004, 4, 2, 88.00, '状态整体较好，课堂专注度高。',                '继续保持正向反馈机制。',                           '2026-04-03', '2026-04-03 17:30:00', '2026-04-03 17:30:00'),
  (4005, 6, 5, 70.50, '近期焦虑感上升，需要更多家庭支持。',          '建议每周一次家校沟通并减少额外压力任务。',       '2026-04-05', '2026-04-05 21:00:00', '2026-04-05 21:00:00');

INSERT INTO ai_recommendations (
  id, student_id, recommended_teacher_id, match_score, reason, created_at
) VALUES
  (5001, 1, 1, 92.30, '学生数学基础需加强，李老师在基础题型训练方面匹配度高。', '2026-03-20 09:00:00'),
  (5002, 2, 2, 89.10, '英语听说需求明显，周老师具备长期乡村英语教学经验。',     '2026-03-21 09:00:00'),
  (5003, 3, 3, 87.50, '语文写作与阅读理解薄弱，陈老师在作文指导上效果稳定。',   '2026-03-28 09:00:00'),
  (5004, 5, 4, 90.20, '物理模型思维训练需求突出，黄老师擅长实验题与概念建模。', '2026-04-01 09:00:00'),
  (5005, 6, 2, 84.80, '英语写作和情绪支持需并行，建议以低负荷高反馈方式推进。', '2026-04-04 09:00:00');

INSERT INTO learning_progress (
  student_id, subject, progress, target_score, notes, created_at, last_updated
) VALUES
  (1, '数学', 68.00, 85.00, '应用题准确率提升中，需继续巩固审题习惯。', '2026-03-20 20:00:00', '2026-04-06 20:00:00'),
  (1, '英语', 61.00, 78.00, '词汇记忆不稳定，建议每日分组复习。',       '2026-03-20 20:00:00', '2026-04-06 20:00:00'),
  (2, '英语', 72.00, 82.00, '听力与口语同步进步，写作仍需结构训练。',   '2026-03-22 20:00:00', '2026-04-06 20:00:00'),
  (2, '数学', 63.50, 75.00, '基础计算稳定，几何题需加强。',             '2026-03-22 20:00:00', '2026-04-05 20:00:00'),
  (3, '语文', 66.50, 80.00, '阅读题提升明显，作文素材积累不足。',       '2026-03-25 20:00:00', '2026-04-06 20:00:00'),
  (3, '英语', 58.00, 72.00, '长句理解困难，建议分层阅读训练。',         '2026-03-25 20:00:00', '2026-04-05 20:00:00'),
  (4, '数学', 74.00, 84.00, '计算能力较好，应用题需要更多场景练习。',   '2026-03-28 20:00:00', '2026-04-06 20:00:00'),
  (5, '物理', 60.00, 78.00, '概念理解在提升，实验记录规范性不足。',     '2026-04-01 20:00:00', '2026-04-06 20:00:00'),
  (6, '英语', 55.00, 70.00, '写作词汇薄弱，建议先完成句型替换训练。',   '2026-03-30 20:00:00', '2026-04-06 20:00:00')
ON DUPLICATE KEY UPDATE
  progress = VALUES(progress),
  target_score = VALUES(target_score),
  notes = VALUES(notes),
  last_updated = VALUES(last_updated);

INSERT INTO resource_shares (
  id, resource_id, student_id, shared_by, shared_at
) VALUES
  (6001, 3001, 1, 2,  '2026-04-02 20:10:00'),
  (6002, 3002, 2, 5,  '2026-04-03 19:40:00'),
  (6003, 3003, 3, 6,  '2026-04-04 18:20:00'),
  (6004, 3004, 5, 12, '2026-04-05 21:15:00'),
  (6005, 3005, 1, 2,  '2026-04-06 20:30:00'),
  (6006, 3006, 6, 5,  '2026-04-06 21:10:00');

INSERT INTO system_settings (setting_key, setting_value) VALUES
  ('platform_name', '乡村助学平台'),
  ('ai_recommendation_threshold', '0.75'),
  ('moderation_bad_words', '傻瓜,笨蛋,白痴,蠢货,滚,去死,垃圾,猪头,脑残,傻逼,操,他妈的,妈的,靠,卧槽,尼玛,TMD,CNM,SB,MD,傻b,煞笔,二货,弱智,神经病,脑瘫,废物'),
  ('resource_review_mode', 'manual'),
  ('chat_retention_days', '180'),
  ('system_notice', '欢迎使用乡村助学平台，请及时完善个人信息。')
ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value);
