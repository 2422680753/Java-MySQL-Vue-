-- 物业管理系统数据库
CREATE DATABASE IF NOT EXISTS property_management DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE property_management;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    phone VARCHAR(20) NOT NULL COMMENT '手机号',
    email VARCHAR(100) COMMENT '邮箱',
    role ENUM('OWNER', 'STAFF', 'ADMIN') NOT NULL DEFAULT 'OWNER' COMMENT '角色',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-禁用',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 业主表
CREATE TABLE IF NOT EXISTS owner (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    room_number VARCHAR(50) NOT NULL COMMENT '房间号',
    floor INT COMMENT '楼层',
    building VARCHAR(50) COMMENT '楼栋',
    balance DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '余额',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_room_number (room_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业主表';

-- 物业人员表
CREATE TABLE IF NOT EXISTS staff (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    department VARCHAR(50) COMMENT '部门',
    position VARCHAR(50) COMMENT '职位',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物业人员表';

-- 费用类型表
CREATE TABLE IF NOT EXISTS fee_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL COMMENT '费用名称',
    code VARCHAR(50) NOT NULL UNIQUE COMMENT '费用代码',
    description VARCHAR(255) COMMENT '描述',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用类型表';

-- 初始费用类型数据
INSERT INTO fee_type (name, code, description) VALUES 
('物业费', 'PROPERTY_FEE', '物业管理费用'),
('水费', 'WATER_FEE', '用水费用'),
('电费', 'ELECTRICITY_FEE', '用电费用');

-- 报修单表
CREATE TABLE IF NOT EXISTS repair_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL COMMENT '业主ID',
    title VARCHAR(100) NOT NULL COMMENT '标题',
    description TEXT COMMENT '详细描述',
    status ENUM('PENDING', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'PENDING' COMMENT '状态',
    priority ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL DEFAULT 'MEDIUM' COMMENT '优先级',
    location VARCHAR(100) COMMENT '位置',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES owner(id) ON DELETE CASCADE,
    INDEX idx_owner_id (owner_id),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报修单表';

-- 报修单图片表
CREATE TABLE IF NOT EXISTS repair_image (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    repair_order_id BIGINT NOT NULL COMMENT '报修单ID',
    image_url VARCHAR(255) NOT NULL COMMENT '图片URL',
    image_name VARCHAR(100) COMMENT '图片名称',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_order(id) ON DELETE CASCADE,
    INDEX idx_repair_order_id (repair_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报修单图片表';

-- 工单分配表
CREATE TABLE IF NOT EXISTS work_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    repair_order_id BIGINT NOT NULL COMMENT '报修单ID',
    assigned_to BIGINT NOT NULL COMMENT '分配给（物业人员ID）',
    assigned_by BIGINT NOT NULL COMMENT '分配人（物业人员ID）',
    status ENUM('ASSIGNED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'ASSIGNED' COMMENT '状态',
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL COMMENT '完成时间',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_order(id) ON DELETE CASCADE,
    FOREIGN KEY (assigned_to) REFERENCES staff(id) ON DELETE CASCADE,
    FOREIGN KEY (assigned_by) REFERENCES staff(id) ON DELETE CASCADE,
    INDEX idx_repair_order_id (repair_order_id),
    INDEX idx_assigned_to (assigned_to),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单分配表';

-- 工单进度表
CREATE TABLE IF NOT EXISTS work_order_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL COMMENT '工单ID',
    status ENUM('ASSIGNED', 'IN_PROGRESS', 'COMPLETED') NOT NULL COMMENT '状态',
    description TEXT COMMENT '进度描述',
    created_by BIGINT NOT NULL COMMENT '创建人ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (work_order_id) REFERENCES work_order(id) ON DELETE CASCADE,
    FOREIGN KEY (created_by) REFERENCES user(id) ON DELETE CASCADE,
    INDEX idx_work_order_id (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单进度表';

-- 费用单表
CREATE TABLE IF NOT EXISTS bill (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL COMMENT '业主ID',
    fee_type_id BIGINT NOT NULL COMMENT '费用类型ID',
    billing_period VARCHAR(20) NOT NULL COMMENT '账单周期（如：2024-01）',
    amount DECIMAL(10,2) NOT NULL COMMENT '金额',
    status ENUM('PENDING', 'PAID', 'OVERDUE') NOT NULL DEFAULT 'PENDING' COMMENT '状态',
    due_date DATE COMMENT '到期日期',
    paid_at TIMESTAMP NULL COMMENT '支付时间',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES owner(id) ON DELETE CASCADE,
    FOREIGN KEY (fee_type_id) REFERENCES fee_type(id) ON DELETE CASCADE,
    INDEX idx_owner_id (owner_id),
    INDEX idx_fee_type_id (fee_type_id),
    INDEX idx_status (status),
    INDEX idx_billing_period (billing_period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用单表';

-- 缴费记录表
CREATE TABLE IF NOT EXISTS payment_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL COMMENT '业主ID',
    bill_id BIGINT NOT NULL COMMENT '费用单ID',
    amount DECIMAL(10,2) NOT NULL COMMENT '支付金额',
    payment_method ENUM('ALIPAY', 'WECHAT', 'CARD', 'CASH') NOT NULL COMMENT '支付方式',
    transaction_id VARCHAR(100) COMMENT '交易流水号',
    paid_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES owner(id) ON DELETE CASCADE,
    FOREIGN KEY (bill_id) REFERENCES bill(id) ON DELETE CASCADE,
    INDEX idx_owner_id (owner_id),
    INDEX idx_bill_id (bill_id),
    INDEX idx_paid_at (paid_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='缴费记录表';

-- 账单明细表
CREATE TABLE IF NOT EXISTS bill_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    bill_id BIGINT NOT NULL COMMENT '费用单ID',
    item_name VARCHAR(100) NOT NULL COMMENT '项目名称',
    unit_price DECIMAL(10,2) COMMENT '单价',
    quantity DECIMAL(10,2) COMMENT '数量',
    amount DECIMAL(10,2) NOT NULL COMMENT '金额',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (bill_id) REFERENCES bill(id) ON DELETE CASCADE,
    INDEX idx_bill_id (bill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单明细表';

-- 插入示例管理员用户
INSERT INTO user (username, password, real_name, phone, email, role, status) VALUES 
('admin', 'admin123', '系统管理员', '13800138000', 'admin@property.com', 'ADMIN', 1);
