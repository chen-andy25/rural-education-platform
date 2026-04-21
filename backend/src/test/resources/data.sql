INSERT INTO users (id, username, password_hash, role, name, is_enabled, created_at, updated_at) VALUES
  (1, 'admin1', '$2b$10$.A3slZw/0suPK0zoxdTpSO8Vk0qseqeq99QOZSQLWCQMwLrUd4L0e', 'admin', '系统管理员', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (2, 'teacher1', '$2b$10$.A3slZw/0suPK0zoxdTpSO8Vk0qseqeq99QOZSQLWCQMwLrUd4L0e', 'teacher', '李老师', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (3, 'student1', '$2b$10$.A3slZw/0suPK0zoxdTpSO8Vk0qseqeq99QOZSQLWCQMwLrUd4L0e', 'student', '张小明', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (4, 'parent1', '$2b$10$.A3slZw/0suPK0zoxdTpSO8Vk0qseqeq99QOZSQLWCQMwLrUd4L0e', 'parent', '王家长', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (5, 'teacher2', '$2b$10$.A3slZw/0suPK0zoxdTpSO8Vk0qseqeq99QOZSQLWCQMwLrUd4L0e', 'teacher', '周老师', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO teachers (id, user_id, subject, experience, specialties, rating, created_at, updated_at) VALUES
  (1, 2, '数学', '6年', '初中数学, 学习规划', 4.8, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (2, 5, '英语', '8年', '词汇训练, 听力提升', 4.7, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO parents (id, user_id, occupation, relationship, created_at, updated_at) VALUES
  (1, 4, '务农', '父亲', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO students (id, user_id, age, grade, school, learning_needs, psychological_status, guardian_id, created_at, updated_at) VALUES
  (1, 3, 13, '初一', '南山中学', '需要稳定辅导节奏', '良好', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO teacher_student_matches (
  id, teacher_id, student_id, requester_type, status, request_message,
  student_confirm, parent_confirm, teacher_confirm, created_at, updated_at
) VALUES
  (1001, 1, 1, 'teacher', 'matched', '已建立辅导关系', TRUE, TRUE, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO teaching_resources (id, teacher_id, title, type, category, file_path, file_size, created_at) VALUES
  (3001, 1, '初一数学练习', '课件', '数学', 'uploads/test_resource.txt', 1234, CURRENT_TIMESTAMP);

INSERT INTO learning_progress (id, student_id, subject, progress, target_score, notes, last_updated, created_at) VALUES
  (4001, 1, '数学', 68.00, 85.00, '应用题正在提升', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO system_settings (id, setting_key, setting_value, created_at, updated_at) VALUES
  (5001, 'platform_name', '乡村助学平台', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (5002, 'ai_recommendation_threshold', '0.75', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (5003, 'moderation_bad_words', '傻瓜,笨蛋,白痴,蠢货', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
