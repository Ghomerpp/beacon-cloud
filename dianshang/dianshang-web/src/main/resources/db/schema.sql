-- 电商采购-仓储-财务管理系统 建表脚本
-- 约定：主键自增 BIGINT，金额 decimal(12,2)，状态字段存英文枚举名

-- ==================== 系统域 ====================

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(50) NOT NULL COMMENT '登录名',
  password VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
  display_name VARCHAR(50) NOT NULL COMMENT '显示名',
  role VARCHAR(20) NOT NULL COMMENT '角色：BOSS/PURCHASER/WAREHOUSE/FINANCE',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY uk_sys_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- ==================== 商品域 ====================

CREATE TABLE IF NOT EXISTS supplier (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '供应商ID',
  shop_name VARCHAR(200) NOT NULL COMMENT '1688店铺名',
  login_id VARCHAR(100) DEFAULT NULL COMMENT '1688会员名',
  company_name VARCHAR(200) DEFAULT NULL COMMENT '公司名',
  location VARCHAR(100) DEFAULT NULL COMMENT '所在地区',
  main_business VARCHAR(300) DEFAULT NULL COMMENT '主营产品',
  rating DECIMAL(3,2) DEFAULT NULL COMMENT '店铺评分',
  source_url VARCHAR(500) DEFAULT NULL COMMENT '1688店铺链接',
  cooperation_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '合作状态：ACTIVE/BLACKLIST',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商(1688店铺)';

CREATE TABLE IF NOT EXISTS offer_1688 (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  offer_id VARCHAR(64) NOT NULL COMMENT '1688商品ID',
  title VARCHAR(300) NOT NULL COMMENT '1688商品标题',
  price_min DECIMAL(12,2) DEFAULT NULL COMMENT '最低价',
  price_max DECIMAL(12,2) DEFAULT NULL COMMENT '最高价',
  moq INT DEFAULT NULL COMMENT '起订量',
  unit VARCHAR(20) DEFAULT NULL COMMENT '单位',
  main_image_url VARCHAR(500) DEFAULT NULL COMMENT '主图URL',
  image_urls LONGTEXT DEFAULT NULL COMMENT '商品图URL列表(JSON)',
  supplier_id BIGINT DEFAULT NULL COMMENT '所属供应商supplier.id',
  source_url VARCHAR(500) DEFAULT NULL COMMENT '1688商品链接',
  category VARCHAR(100) DEFAULT NULL COMMENT '类目',
  sales_info VARCHAR(100) DEFAULT NULL COMMENT '成交/销量快照',
  raw_json LONGTEXT DEFAULT NULL COMMENT '采集原始数据(JSON)',
  collected_at DATETIME DEFAULT NULL COMMENT '采集时间',
  UNIQUE KEY uk_offer_1688_offer_id (offer_id),
  KEY idx_offer_1688_supplier (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='1688商品快照(真实采集)';

CREATE TABLE IF NOT EXISTS sku (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '商品ID',
  sku_code VARCHAR(50) NOT NULL COMMENT '内部商品编码',
  name VARCHAR(200) NOT NULL COMMENT '内部商品名称',
  category VARCHAR(100) DEFAULT NULL COMMENT '类目',
  spec VARCHAR(200) DEFAULT NULL COMMENT '规格',
  unit VARCHAR(20) NOT NULL DEFAULT '个' COMMENT '单位',
  custom_flag TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否定制品',
  safety_stock INT NOT NULL DEFAULT 0 COMMENT '安全库存(低于触发采购)',
  reference_price DECIMAL(12,2) DEFAULT NULL COMMENT '跨境店铺参考售价(模拟)',
  sellable TINYINT(1) NOT NULL DEFAULT 0 COMMENT '店铺可卖状态(模拟店铺)',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/DISABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_sku_code (sku_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内部商品(SKU)';

CREATE TABLE IF NOT EXISTS sku_image (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '图片ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  image_path VARCHAR(500) NOT NULL COMMENT '图片路径(相对本机data/images)',
  source VARCHAR(20) NOT NULL DEFAULT 'OFFER' COMMENT '来源：OFFER(1688商品图)/STAFF_PHOTO(员工拍照)/OTHER',
  is_primary TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否主图',
  ai_description TEXT DEFAULT NULL COMMENT '视觉模型生成的图片描述',
  ai_keywords VARCHAR(500) DEFAULT NULL COMMENT '视觉模型提取的关键词(逗号分隔)',
  embedding LONGTEXT DEFAULT NULL COMMENT '向量(JSON数组)',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  KEY idx_sku_image_sku (sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片(AI以图搜品用)';

CREATE TABLE IF NOT EXISTS sku_source (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '货源ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  offer_id VARCHAR(64) NOT NULL COMMENT '1688商品ID',
  supplier_id BIGINT NOT NULL COMMENT '供应商ID',
  purchase_price DECIMAL(12,2) NOT NULL COMMENT '采购单价',
  moq INT NOT NULL DEFAULT 1 COMMENT '起订量',
  is_default TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否默认货源',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/DISABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY uk_sku_source (sku_id, offer_id),
  KEY idx_sku_source_offer (offer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU与1688货源映射';

-- ==================== 仓储域 ====================

CREATE TABLE IF NOT EXISTS warehouse (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '仓库ID',
  name VARCHAR(100) NOT NULL COMMENT '仓库名',
  code VARCHAR(30) NOT NULL COMMENT '仓库编码',
  address VARCHAR(200) DEFAULT NULL COMMENT '地址',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY uk_warehouse_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库';

CREATE TABLE IF NOT EXISTS stock (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
  on_hand INT NOT NULL DEFAULT 0 COMMENT '在库数量',
  available INT NOT NULL DEFAULT 0 COMMENT '可用(可卖)数量',
  in_transit INT NOT NULL DEFAULT 0 COMMENT '在途数量',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_stock (sku_id, warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存余额(SKU×仓库)';

CREATE TABLE IF NOT EXISTS stock_movement (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '流水ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
  change_type VARCHAR(20) NOT NULL COMMENT '变动类型：INBOUND(入库)/SALES_OUT(销售出库)/ADJUST(调整)',
  quantity INT NOT NULL COMMENT '变动数量(入库为正，出库为负)',
  before_qty INT NOT NULL COMMENT '变动前数量',
  after_qty INT NOT NULL COMMENT '变动后数量',
  source_type VARCHAR(30) DEFAULT NULL COMMENT '来源单据类型：INBOUND_ORDER/SALES_ORDER/MANUAL',
  source_no VARCHAR(50) DEFAULT NULL COMMENT '来源单号',
  remark VARCHAR(200) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  KEY idx_movement_sku (sku_id),
  KEY idx_movement_source (source_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存流水';

-- ==================== 采购域 ====================

CREATE TABLE IF NOT EXISTS purchase_need (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '需求ID',
  need_no VARCHAR(50) NOT NULL COMMENT '需求单号',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  current_stock INT NOT NULL DEFAULT 0 COMMENT '触发时库存',
  safety_stock INT NOT NULL DEFAULT 0 COMMENT '触发时安全库存',
  suggest_qty INT NOT NULL COMMENT '建议采购量',
  reason VARCHAR(30) NOT NULL COMMENT '触发原因：SHORTAGE(断货)/LOW_STOCK(低库存)',
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '状态：OPEN(待处理)/CONVERTED(已生成采购单)/CLOSED',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  closed_at DATETIME DEFAULT NULL COMMENT '关闭/处理时间',
  UNIQUE KEY uk_purchase_need_no (need_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购需求(缺货/低库存触发)';

CREATE TABLE IF NOT EXISTS purchase_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '采购单ID',
  po_no VARCHAR(50) NOT NULL COMMENT '采购单号',
  supplier_id BIGINT NOT NULL COMMENT '供应商ID',
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT(待下单)/ORDERED(已下单待支付)/PAID(已支付)/PARTIAL(部分到货)/RECEIVED(已到齐)/SETTLED(已对账结算)/CLOSED',
  platform_order_no VARCHAR(64) DEFAULT NULL COMMENT '1688模拟订单号',
  total_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '采购单总金额',
  paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '1688订单已支付金额(模拟拉取)',
  supplier_claimed_qty INT DEFAULT NULL COMMENT '供应商/采购申报已发数量(收货结束时填写)',
  logistics_no VARCHAR(64) DEFAULT NULL COMMENT '快递单号(支付后模拟生成)',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  ordered_at DATETIME DEFAULT NULL COMMENT '1688下单时间',
  paid_at DATETIME DEFAULT NULL COMMENT '1688支付时间',
  remark VARCHAR(300) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_purchase_order_no (po_no),
  KEY idx_po_supplier (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购单';

CREATE TABLE IF NOT EXISTS purchase_order_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '采购单行ID',
  po_id BIGINT NOT NULL COMMENT '采购单ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  offer_id VARCHAR(64) DEFAULT NULL COMMENT '1688商品ID',
  quantity INT NOT NULL COMMENT '采购数量',
  unit_price DECIMAL(12,2) NOT NULL COMMENT '采购单价',
  amount DECIMAL(12,2) NOT NULL COMMENT '行金额',
  received_qty INT NOT NULL DEFAULT 0 COMMENT '累计到货数量',
  qualified_qty INT NOT NULL DEFAULT 0 COMMENT '累计合格数量',
  damaged_qty INT NOT NULL DEFAULT 0 COMMENT '累计破损数量',
  KEY idx_po_item_po (po_id),
  KEY idx_po_item_sku (sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购单行';

-- ==================== 收货/入库域 ====================

CREATE TABLE IF NOT EXISTS arrival_batch (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '批次ID',
  batch_no VARCHAR(50) NOT NULL COMMENT '到货批次号',
  po_id BIGINT NOT NULL COMMENT '采购单ID',
  warehouse_id BIGINT NOT NULL COMMENT '收货仓库ID',
  status VARCHAR(20) NOT NULL DEFAULT 'ARRIVED' COMMENT '状态：ARRIVED(待收货质检)/CHECKED(已质检)/STORED(已入库)',
  logistics_no VARCHAR(64) DEFAULT NULL COMMENT '物流单号(模拟)',
  arrived_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '到货时间',
  received_by BIGINT DEFAULT NULL COMMENT '收货人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY uk_arrival_batch_no (batch_no),
  KEY idx_batch_po (po_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='到货批次';

CREATE TABLE IF NOT EXISTS receipt_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '质检行ID',
  batch_id BIGINT NOT NULL COMMENT '到货批次ID',
  po_item_id BIGINT NOT NULL COMMENT '采购单行ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  arrived_qty INT NOT NULL COMMENT '本批到货数(点数)',
  qualified_qty INT NOT NULL COMMENT '本批合格数',
  damaged_qty INT NOT NULL DEFAULT 0 COMMENT '本批破损数',
  remark VARCHAR(200) DEFAULT NULL COMMENT '备注',
  checked_at DATETIME DEFAULT NULL COMMENT '质检时间',
  KEY idx_receipt_item_batch (batch_id),
  KEY idx_receipt_item_po_item (po_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货质检行';

CREATE TABLE IF NOT EXISTS inbound_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '入库单ID',
  inbound_no VARCHAR(50) NOT NULL COMMENT '入库单号',
  batch_id BIGINT NOT NULL COMMENT '到货批次ID',
  warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
  total_qty INT NOT NULL COMMENT '合格入库总数',
  status VARCHAR(20) NOT NULL DEFAULT 'STORED' COMMENT '状态：STORED(已入库)',
  created_by BIGINT DEFAULT NULL COMMENT '操作人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  UNIQUE KEY uk_inbound_no (inbound_no),
  KEY idx_inbound_batch (batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入库单';

-- ==================== 财务域 ====================

CREATE TABLE IF NOT EXISTS reconciliation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '对账单ID',
  recon_no VARCHAR(50) NOT NULL COMMENT '对账单号',
  po_id BIGINT NOT NULL COMMENT '采购单ID',
  purchased_amount DECIMAL(12,2) NOT NULL COMMENT '名义采购金额(全量)',
  payable_amount DECIMAL(12,2) NOT NULL COMMENT '应付金额(合格数×单价)',
  deduction_amount DECIMAL(12,2) NOT NULL COMMENT '扣减金额((破损+未发)×单价)',
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING(待老板确认)/CONFIRMED(已确认待付)/PAID(已付款)',
  generated_by BIGINT DEFAULT NULL COMMENT '生成人(财务)',
  generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  confirmed_by BIGINT DEFAULT NULL COMMENT '确认人(老板)',
  confirmed_at DATETIME DEFAULT NULL COMMENT '确认时间',
  remark VARCHAR(300) DEFAULT NULL COMMENT '备注',
  UNIQUE KEY uk_recon_no (recon_no),
  UNIQUE KEY uk_recon_po (po_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购对账单';

CREATE TABLE IF NOT EXISTS reconciliation_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '对账明细ID',
  recon_id BIGINT NOT NULL COMMENT '对账单ID',
  po_item_id BIGINT NOT NULL COMMENT '采购单行ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  ordered_qty INT NOT NULL COMMENT '采购数量',
  received_qty INT NOT NULL DEFAULT 0 COMMENT '累计到货数量',
  qualified_qty INT NOT NULL DEFAULT 0 COMMENT '累计合格数量',
  damaged_qty INT NOT NULL DEFAULT 0 COMMENT '累计破损数量',
  missing_qty INT NOT NULL DEFAULT 0 COMMENT '未发数量(采购数-到货数)',
  unit_price DECIMAL(12,2) NOT NULL COMMENT '采购单价',
  payable_amount DECIMAL(12,2) NOT NULL COMMENT '应付金额(合格数×单价)',
  deduction_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '扣减金额((破损+未发)×单价)',
  diff_type VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT '差异类型：NONE/DAMAGED/MISSING/MIXED',
  handle_way VARCHAR(20) NOT NULL DEFAULT 'DEDUCT' COMMENT '处理方式(仅跟进标记，不影响金额)：DEDUCT(扣减不付)/CLAIM(标记索赔)',
  remark VARCHAR(200) DEFAULT NULL COMMENT '备注',
  KEY idx_recon_item_recon (recon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对账明细(含差异)';

CREATE TABLE IF NOT EXISTS payment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '付款ID',
  payment_no VARCHAR(50) NOT NULL COMMENT '付款单号',
  recon_id BIGINT NOT NULL COMMENT '对账单ID',
  po_id BIGINT NOT NULL COMMENT '采购单ID',
  amount DECIMAL(12,2) NOT NULL COMMENT '付款金额',
  status VARCHAR(20) NOT NULL DEFAULT 'PAID' COMMENT '状态：PAID(已付款)',
  paid_by BIGINT DEFAULT NULL COMMENT '付款操作人',
  paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '付款时间',
  remark VARCHAR(200) DEFAULT NULL COMMENT '备注',
  UNIQUE KEY uk_payment_no (payment_no),
  KEY idx_payment_recon (recon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='付款记录';

-- ==================== 店铺侧(模拟) ====================

CREATE TABLE IF NOT EXISTS shortage_ticket (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '断货记录ID',
  sku_id BIGINT NOT NULL COMMENT '商品ID',
  start_at DATETIME NOT NULL COMMENT '断货开始时间',
  end_at DATETIME DEFAULT NULL COMMENT '恢复有货时间',
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '状态：OPEN(断货中)/RESOLVED(已恢复)',
  remark VARCHAR(200) DEFAULT NULL COMMENT '备注',
  KEY idx_shortage_sku (sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺断货记录(模拟店铺)';
