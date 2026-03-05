-- 01_init.sql (inv_warn 初始化脚本：3张表 + 虚拟列安全库存 + 模拟数据)

CREATE DATABASE IF NOT EXISTS inv_warn
  DEFAULT CHARSET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE inv_warn;

-- 为了可重复初始化：先删表（注意顺序：有外键时应先删子表；此处未建外键，但保留好习惯）
DROP TABLE IF EXISTS transfer_suggestion;
DROP TABLE IF EXISTS alert_record;
DROP TABLE IF EXISTS t_inventory;

-- =========================
-- 1) 库存主表：t_inventory
-- =========================
CREATE TABLE t_inventory (
  id             BIGINT PRIMARY KEY AUTO_INCREMENT,
  sku_code       VARCHAR(50) NOT NULL COMMENT '商品标准编码，如 SKU001~SKU005',
  node_type      ENUM('SUPPLIER','WAREHOUSE','STORE') NOT NULL COMMENT '节点类型',
  node_id        VARCHAR(30) NOT NULL COMMENT '节点ID，如WAREHOUSE_01、STORE_02',
  current_qty    INT NOT NULL DEFAULT 0 COMMENT '当前可用库存数量(>=0)',
  avg_daily_sale DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '近7日日均销量(件/天)，用于计算安全库存',
  lead_time      INT NOT NULL DEFAULT 0 COMMENT '补货周期(天)：供应商0、仓库3、门店2',

  -- 安全库存虚拟列（示例文档口径）
  safe_stock INT
    GENERATED ALWAYS AS (
      CASE
        WHEN avg_daily_sale = 0 THEN 10
        ELSE CEIL(avg_daily_sale * lead_time * 1.5)
      END
    ) STORED
    COMMENT '安全库存(虚拟列)：avg_daily_sale=0则10，否则CEIL(avg_daily_sale*lead_time*1.5)',

  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  UNIQUE KEY uk_node_sku (sku_code, node_type, node_id),
  KEY idx_sku (sku_code),
  KEY idx_node (node_type, node_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 预置模拟数据：6节点 × 5SKU = 30行
-- 节点：SUPPLIER_01 / WAREHOUSE_01 WAREHOUSE_02 / STORE_01 STORE_02 STORE_03
INSERT INTO t_inventory (sku_code, node_type, node_id, current_qty, avg_daily_sale, lead_time) VALUES
-- ===== SKU001（对齐示例关键行：SUPPLIER_01=500, WAREHOUSE_01=100, STORE_01=15, STORE_02=8）=====
('SKU001','SUPPLIER','SUPPLIER_01', 500, 0.00, 0),
('SKU001','WAREHOUSE','WAREHOUSE_01',100, 8.50, 3),
('SKU001','WAREHOUSE','WAREHOUSE_02', 90, 7.20, 3),
('SKU001','STORE','STORE_01',      15, 5.20, 2),
('SKU001','STORE','STORE_02',       8, 4.80, 2),
('SKU001','STORE','STORE_03',      12, 4.30, 2),

-- ===== SKU002（对齐示例关键行：WAREHOUSE_02=80, STORE_02=10；并包含示例行：STORE_03=2）=====
('SKU002','SUPPLIER','SUPPLIER_01', 520, 0.00, 0),
('SKU002','WAREHOUSE','WAREHOUSE_01', 80, 6.00, 3),
('SKU002','WAREHOUSE','WAREHOUSE_02', 80, 6.00, 3),
('SKU002','STORE','STORE_01',       16, 4.60, 2),
('SKU002','STORE','STORE_02',       10, 4.00, 2),
('SKU002','STORE','STORE_03',        2, 5.50, 2),

-- ===== SKU003（对齐示例关键行：SUPPLIER_01=300, WAREHOUSE_02=60, STORE_01=5）=====
('SKU003','SUPPLIER','SUPPLIER_01', 300, 0.00, 0),
('SKU003','WAREHOUSE','WAREHOUSE_01', 70, 7.80, 3),
('SKU003','WAREHOUSE','WAREHOUSE_02', 60, 9.00, 3),
('SKU003','STORE','STORE_01',        5, 6.30, 2),
('SKU003','STORE','STORE_02',       11, 3.10, 2),
('SKU003','STORE','STORE_03',        9, 2.70, 2),

-- ===== SKU004 =====
('SKU004','SUPPLIER','SUPPLIER_01', 600, 0.00, 0),
('SKU004','WAREHOUSE','WAREHOUSE_01',140, 9.10, 3),
('SKU004','WAREHOUSE','WAREHOUSE_02',130, 8.20, 3),
('SKU004','STORE','STORE_01',       22, 6.10, 2),
('SKU004','STORE','STORE_02',       18, 5.40, 2),
('SKU004','STORE','STORE_03',       15, 4.90, 2),

-- ===== SKU005 =====
('SKU005','SUPPLIER','SUPPLIER_01', 450, 0.00, 0),
('SKU005','WAREHOUSE','WAREHOUSE_01', 85, 4.80, 3),
('SKU005','WAREHOUSE','WAREHOUSE_02', 75, 4.20, 3),
('SKU005','STORE','STORE_01',       12, 2.60, 2),
('SKU005','STORE','STORE_02',       10, 2.20, 2),
('SKU005','STORE','STORE_03',        8, 1.90, 2);

-- =========================
-- 2) 预警记录表：alert_record
-- =========================
CREATE TABLE alert_record (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  sku_code    VARCHAR(50) NOT NULL COMMENT '关联商品编码',
  node_id     VARCHAR(30) NOT NULL COMMENT '触发预警的节点ID',
  alert_level ENUM('RED','YELLOW','GREEN_SUGGESTION') NOT NULL COMMENT '预警级别',
  message     TEXT NOT NULL COMMENT '预警描述文本',
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '预警生成时间',
  KEY idx_alert_sku_node (sku_code, node_id),
  KEY idx_alert_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO alert_record (id, sku_code, node_id, alert_level, message, created_at) VALUES
(1,'SKU001','STORE_02','YELLOW','当前库存(8)低于安全库存(15)，建议补货','2024-06-15 10:23:15'),
(2,'SKU002','STORE_03','RED','当前库存(2)低于安全库存(17)的50%，紧急缺货！','2024-06-15 11:05:30'),
(3,'SKU003','STORE_01','RED','当前库存(5)低于安全库存(19)的50%，紧急缺货！','2024-06-15 14:18:42'),
(4,'SKU001','WAREHOUSE_01','GREEN_SUGGESTION','可向 STORE_02 调剂库存（冗余量充足）','2024-06-15 10:24:00'),
(5,'SKU003','WAREHOUSE_02','GREEN_SUGGESTION','可向 STORE_01 调剂库存（冗余量充足）','2024-06-15 14:19:10');

-- =========================
-- 3) 调剂建议表：transfer_suggestion
-- =========================
CREATE TABLE transfer_suggestion (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  from_node     VARCHAR(30) NOT NULL COMMENT '调出方节点ID',
  to_node       VARCHAR(30) NOT NULL COMMENT '调入方节点ID',
  sku_code      VARCHAR(50) NOT NULL COMMENT '商品编码',
  suggested_qty INT NOT NULL COMMENT '建议调拨数量',
  status        ENUM('PENDING','ACCEPTED','REJECTED') NOT NULL DEFAULT 'PENDING' COMMENT '建议状态',
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建议生成时间',
  KEY idx_ts_sku (sku_code),
  KEY idx_ts_nodes (from_node, to_node),
  KEY idx_ts_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO transfer_suggestion (id, from_node, to_node, sku_code, suggested_qty, status, created_at) VALUES
(1,'WAREHOUSE_01','STORE_02','SKU001',10,'PENDING','2024-06-15 10:24:00'),
(2,'WAREHOUSE_02','STORE_01','SKU003',15,'PENDING','2024-06-15 14:19:10'),
(3,'WAREHOUSE_01','STORE_03','SKU002', 8,'ACCEPTED','2024-06-15 11:10:22'),
(4,'WAREHOUSE_02','STORE_02','SKU001', 5,'REJECTED','2024-06-15 10:30:45');