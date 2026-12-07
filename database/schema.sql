-- VirtuHub MySQL schema (MySQL 8+)
-- Tables: users, leave_requests, projects, project_developers, tasks,
--         daily_work, flags, notifications, chat_messages, leave_queries,
--         attendance_logs, password_reset_tokens

CREATE DATABASE IF NOT EXISTS virtuhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE virtuhub;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(120) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    availability_status VARCHAR(20) NOT NULL,
    specialization VARCHAR(80) NULL,
    created_by_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_created_by FOREIGN KEY (created_by_id) REFERENCES users(id),
    CONSTRAINT chk_users_role CHECK (role IN ('PM', 'DEVELOPER')),
    CONSTRAINT chk_users_status CHECK (availability_status IN ('ACTIVE', 'INACTIVE', 'ON_LEAVE'))
);

CREATE TABLE IF NOT EXISTS leave_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    developer_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    pm_response VARCHAR(1000),
    reviewed_by_id BIGINT NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_leave_developer FOREIGN KEY (developer_id) REFERENCES users(id),
    CONSTRAINT fk_leave_reviewed_by FOREIGN KEY (reviewed_by_id) REFERENCES users(id),
    CONSTRAINT chk_leave_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE TABLE IF NOT EXISTS projects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    start_date DATE,
    end_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    pm_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_projects_pm FOREIGN KEY (pm_id) REFERENCES users(id),
    CONSTRAINT chk_projects_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ON_HOLD'))
);

CREATE TABLE IF NOT EXISTS project_developers (
    project_id BIGINT NOT NULL,
    developer_id BIGINT NOT NULL,
    PRIMARY KEY (project_id, developer_id),
    CONSTRAINT fk_pd_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_pd_developer FOREIGN KEY (developer_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(3000),
    status VARCHAR(20) NOT NULL,
    deadline DATE NOT NULL,
    project_id BIGINT NOT NULL,
    assignee_id BIGINT NULL,
    created_by_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tasks_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_assignee FOREIGN KEY (assignee_id) REFERENCES users(id),
    CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by_id) REFERENCES users(id),
    CONSTRAINT chk_task_status CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE', 'DELAYED', 'STUCK'))
);

CREATE TABLE IF NOT EXISTS daily_work (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    developer_id BIGINT NOT NULL,
    project_id BIGINT NULL,
    task_id BIGINT NULL,
    work_date DATE NOT NULL,
    summary VARCHAR(4000) NOT NULL,
    hours_spent DOUBLE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_daily_work_dev_date (developer_id, work_date),
    CONSTRAINT fk_dw_developer FOREIGN KEY (developer_id) REFERENCES users(id),
    CONSTRAINT fk_dw_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_dw_task FOREIGN KEY (task_id) REFERENCES tasks(id)
);

CREATE TABLE IF NOT EXISTS flags (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(30) NOT NULL,
    reason VARCHAR(2000) NOT NULL,
    raised_by_id BIGINT NOT NULL,
    developer_id BIGINT NULL,
    task_id BIGINT NULL,
    project_id BIGINT NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_flags_raised_by FOREIGN KEY (raised_by_id) REFERENCES users(id),
    CONSTRAINT fk_flags_developer FOREIGN KEY (developer_id) REFERENCES users(id),
    CONSTRAINT fk_flags_task FOREIGN KEY (task_id) REFERENCES tasks(id),
    CONSTRAINT fk_flags_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT chk_flag_type CHECK (type IN ('DELAYED', 'STUCK', 'ISSUE_PRONE'))
);

-- Part 3: notifications, team chat, leave queries
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    reference VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_recipient FOREIGN KEY (recipient_id) REFERENCES users(id),
    CONSTRAINT chk_notif_type CHECK (type IN ('DEADLINE', 'FLAG'))
);

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    content VARCHAR(4000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_sender FOREIGN KEY (sender_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS leave_queries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    developer_id BIGINT NOT NULL,
    pm_id BIGINT NOT NULL,
    query_date DATE NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message VARCHAR(4000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    pm_reply VARCHAR(4000),
    replied_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_lq_developer FOREIGN KEY (developer_id) REFERENCES users(id),
    CONSTRAINT fk_lq_pm FOREIGN KEY (pm_id) REFERENCES users(id),
    CONSTRAINT chk_lq_status CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED'))
);

-- Attendance tracking
CREATE TABLE IF NOT EXISTS attendance_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    attendance_date DATE NOT NULL,
    check_in_at TIMESTAMP NULL,
    check_out_at TIMESTAMP NULL,
    break_started_at TIMESTAMP NULL,
    total_break_minutes INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    notes VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_attendance_user_date (user_id, attendance_date),
    CONSTRAINT fk_attendance_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT chk_attendance_status CHECK (status IN ('PRESENT', 'LATE', 'HALF_DAY', 'ABSENT', 'ON_LEAVE'))
);

-- Password reset OTPs (6-digit code hashed; never returned by API)
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    otp_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);