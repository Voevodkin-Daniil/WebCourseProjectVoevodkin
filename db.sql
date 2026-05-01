-- Включаем расширение для UUID (опционально, для уникальных имён файлов)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- =========================
-- Пользователи и роли
-- =========================

CREATE TABLE my_user (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE role (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE user_role (
    user_id BIGINT NOT NULL REFERENCES my_user(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES role(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX idx_users_username ON my_user(username);
CREATE INDEX idx_user_roles_user_id ON user_role(user_id);
CREATE INDEX idx_user_roles_role_id ON user_role(role_id);

-- =========================
-- Справочник алгоритмов
-- =========================

CREATE TABLE algorithm (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT
);

-- =========================
-- Пресеты обработки
-- =========================

CREATE TABLE preset (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES my_user(id) ON DELETE CASCADE,
    algorithm_id BIGINT NOT NULL REFERENCES algorithm(id) ON DELETE CASCADE,
    color_count INTEGER NOT NULL CHECK (color_count BETWEEN 2 AND 255),
    is_color BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_presets_user_id ON preset(user_id);
CREATE INDEX idx_presets_algorithm_id ON preset(algorithm_id);

-- =========================
-- Оригинальные изображения
-- =========================

CREATE TABLE image (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES my_user(id) ON DELETE CASCADE,
    original_filename VARCHAR(512) NOT NULL,
    storage_path VARCHAR(1024) NOT NULL,
    file_size BIGINT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_images_user_id ON image(user_id);
CREATE INDEX idx_images_created_at ON image(created_at);

-- =========================
-- Результаты обработки
-- =========================

CREATE TABLE processed_image (
    id BIGSERIAL PRIMARY KEY,
    original_image_id BIGINT NOT NULL REFERENCES image(id) ON DELETE CASCADE,
    preset_id BIGINT REFERENCES preset(id) ON DELETE SET NULL,
    storage_path VARCHAR(1024) NOT NULL,
    file_size BIGINT,
    processing_time_ms INTEGER,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_processed_original_image_id ON processed_image(original_image_id);
CREATE INDEX idx_processed_preset_id ON processed_image(preset_id);