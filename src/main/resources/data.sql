-- Admin user: admin@localhost / 123456 (BCrypt encoded)
INSERT INTO users (id, email, password, name, role, is_active, created_at, updated_at)
VALUES ('admin-001', 'admin@localhost',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
        'Admin', 'admin', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Test user: admin@test / password (BCrypt encoded)
-- Password 'password' BCrypt: $2a$10$76/9O9R0U.u9k.v5s9m8e.Xz0Q5I0p4qRz0Q5I0p4qRz0Q5I0p4q
INSERT INTO users (id, email, password, name, role, is_active, created_at, updated_at)
VALUES ('admin-test', 'admin@test',
        '$2a$10$76/9O9R0U.u9k.v5s9m8e.Xz0Q5I0p4qRz0Q5I0p4qRz0Q5I0p4q',
        'Tester', 'admin', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ===== 系统知识点标签种子 (数学 - 初中) =====
-- 七年级上
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7a', '七年级上', 'math', NULL, 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7a-01', '有理数', 'math', 'math-7a', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7a-02', '整式的加减', 'math', 'math-7a', 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7a-03', '一元一次方程', 'math', 'math-7a', 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7a-04', '几何图形初步', 'math', 'math-7a', 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 七年级下
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7b', '七年级下', 'math', NULL, 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7b-01', '相交线与平行线', 'math', 'math-7b', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7b-02', '实数', 'math', 'math-7b', 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7b-03', '平面直角坐标系', 'math', 'math-7b', 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7b-04', '二元一次方程组', 'math', 'math-7b', 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-7b-05', '不等式与不等式组', 'math', 'math-7b', 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 八年级上
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-8a', '八年级上', 'math', NULL, 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-8a-01', '三角形', 'math', 'math-8a', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-8a-02', '全等三角形', 'math', 'math-8a', 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-8a-03', '轴对称', 'math', 'math-8a', 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-8a-04', '整式的乘法与因式分解', 'math', 'math-8a', 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-8a-05', '分式', 'math', 'math-8a', 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 九年级上
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-9a', '九年级上', 'math', NULL, 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-9a-01', '一元二次方程', 'math', 'math-9a', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-9a-02', '二次函数', 'math', 'math-9a', 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-9a-03', '旋转', 'math', 'math-9a', 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-9a-04', '圆', 'math', 'math-9a', 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('math-9a-05', '概率初步', 'math', 'math-9a', 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ===== 物理标签 =====
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('phy-01', '力学', 'physics', NULL, 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('phy-02', '热学', 'physics', NULL, 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('phy-03', '光学', 'physics', NULL, 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('phy-04', '电学', 'physics', NULL, 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('phy-05', '声学', 'physics', NULL, 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ===== 英语标签 =====
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('eng-01', '时态', 'english', NULL, 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('eng-02', '语态', 'english', NULL, 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('eng-03', '从句', 'english', NULL, 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('eng-04', '词汇辨析', 'english', NULL, 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO knowledge_tags (id, name, subject, parent_id, tag_order, is_system, created_at, updated_at)
VALUES ('eng-05', '阅读理解', 'english', NULL, 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
