# 老王电商采购仓储系统

面向跨境电商老板老王的「商品 - 采购 - 仓库 - 财务」全链路管理系统：用一张图找到是哪个 SKU、该找哪家 1688 供应商采购；完整管理一批货从断货决定采购到入库可卖、再到按实收对账付款的全过程。

## 背景痛点

老王做跨境电商，几千个 SKU、两个国内仓，货主要从 1688 采购。其中很多是定制品，没有统一名称和型号，员工手里常常只有一张图。上周订了 100 个杯子：货分两批到，有几个坏的，还有几个供应商一直没发；采购说货到齐了，仓库说没收够，财务不知道该付多少钱，店铺已经断货两天。

本系统针对性地解决：

| 痛点 | 系统能力 |
|---|---|
| 只有一张图，不知道是哪个商品、该找谁采购 | **以图搜品**：视觉大模型识别 + 向量检索，返回 Top-5 SKU 及其默认供应商/1688 货源/采购价 |
| 货分两批到、有破损、有未发，说不清 | **分批到货 → 质检（合格/破损）→ 入库** 三段式，逐批留痕，采购单行动态累计到货/合格/破损 |
| 采购说齐了、仓库没收够、财务不敢付 | **对账按实收合格数算应付**：应付 = 合格数×单价，破损+未发 扣减；财务生成 → 老板确认 → 财务付款，采购单结案 |
| 店铺断货 | 断货记录 + 安全库存预警驱动采购；合格品入库即变可卖、自动关闭断货记录 |

## 技术栈

- 后端：Java 17、Spring Boot 3.5.7、MyBatis-Plus 3.5.12、MySQL 8（多模块 Maven：common / domain / service / web）
- 前端：Vue 3 + Vite + Element Plus + Pinia + Vue Router + Axios（`dianshang-frontend`）
- AI：智谱开放平台 `glm-4v-flash`（看图生成结构化商品描述）+ `embedding-2`（文本向量）
- 1688 数据：Python 标准库采集脚本（带 Cookie 调 1688 搜索页 mtop JSON 接口），134 个真实商品 / 96 家真实店铺已入库

## 目录结构

```
dianshang/
├── dianshang-common/      通用：Result、BusinessException
├── dianshang-domain/      实体、Mapper、DTO
├── dianshang-service/     业务：采购/仓储/财务/品/AI/认证/看板/演示数据
├── dianshang-web/         启动壳：Controller、拦截器、配置、schema.sql
├── dianshang-frontend/    Vue3 前端
├── scripts/crawler/       1688 真实数据采集脚本 fetch_1688.py
├── data/                  本地数据（不入库）：images/、json_1688/、raw_1688/
├── docs/                  数据库设计、演示流程脚本、视频讲解要点
├── start-backend.bat      一键启动后端
└── start-frontend.bat     一键启动前端
```

## 环境要求

- JDK 17（`JAVA_HOME` 指向 17）、Maven 3.9+、Node 20+、Python 3.10+
- MySQL 8（默认 `127.0.0.1:3306`，账号 `root`，密码 `root`，可用环境变量 `MYSQL_URL / MYSQL_USERNAME / MYSQL_PASSWORD` 覆盖）

## 首次准备（一次即可）

1. 建库：
   ```sql
   CREATE DATABASE IF NOT EXISTS dianshang DEFAULT CHARACTER SET utf8mb4;
   ```
2. 配置 AI Key：在 `dianshang-web/src/main/resources/application-local.yml` 填 `zhipu.api-key`（`open.bigmodel.cn` 获取，`glm-4v-flash` / `embedding-2` 有免费额度）。
3. 采集 1688 真实数据（需要 1688 登录 Cookie）：
   ```bash
   # 将 1688 网页请求头里的 Cookie 整串保存到 1688_cookie.txt（已 gitignore）
   python scripts/crawler/fetch_1688.py batch --pages 2
   python scripts/crawler/fetch_1688.py download-images
   ```
4. 启动后端（首次自动建表；若未导入商品会提示），然后导入并初始化演示数据：
   ```bash
   curl -X POST http://127.0.0.1:8081/api/admin/import-1688   # 导入真实 offer/供应商（134 个 offer、96 家店铺）
   # 老板登录后右上角「重置演示数据」或调用 POST /api/admin/reset-demo
   ```
   > 若库中已有 offer 且用户表为空，首次启动会自动完成演示数据初始化。演示图片（`data/images/skus/`、`data/images/staff/`）随项目数据目录提供。
5. 调用一次 `POST /api/ai/index-images` 建立图片索引（幂等，已索引的跳过）。

## 日常启动

- 双击 `start-backend.bat`（后端 http://127.0.0.1:8081）
- 双击 `start-frontend.bat`（前端 http://localhost:5173）
- 浏览器打开 **http://localhost:5173/**

也可以手动：

```bash
# 后端
mvn -DskipTests package
java -jar dianshang-web/target/dianshang-web-1.0.0-SNAPSHOT.jar
# 前端
cd dianshang-frontend && npm install && npm run dev
```

## 演示账号（密码均为 123456）

| 账号 | 角色 | 能做什么 |
|---|---|---|
| boss | 老王（老板） | 看板；所有页面只读；确认对账单；重置演示数据 |
| purchaser | 采购员小李 | 扫描预警、发起采购、建采购单、1688 下单、同步订单、确认收货结束、以图搜品 |
| warehouse | 仓管小张 | 登记到货批次、质检、入库、确认收货结束；看库存流水 |
| finance | 财务小刘 | 查看自动生成的对账单、修改差异处理方式、付款、看付款记录 |

## 核心业务流程

```
断货/低库存(预警扫描, 扣除在途、已有在途采购不重复生成需求)
  → 采购需求 → 建采购单(绑定真实1688货源/供应商) → 1688模拟下单(记在途) → 同步订单(视为已支付)
  → [可多批, 可入不同仓库(义乌仓/深圳仓)] 到货批次登记 → 质检(合格+破损=到货数) → 入库(写库存流水、扣在途, 可卖=总可用>0, 关闭断货)
  → 确认收货结束(记录供应商/采购申报已发数: 全部收齐=已收齐, 有未发=短收结束)
  → 收货结束自动生成对账单(应付=合格×单价, 扣减=(破损+未发)×单价; 处理方式仅跟进标记) → 老板确认 → 财务付款 → 采购单结案
  ⇄ 模拟店铺销售出库(扣库存, 总可用归零→不可卖+新建断货记录, 补货入库后恢复可卖)

以图搜品：上传图片 → 视觉模型描述 → embedding → 余弦相似度 → Top-5 SKU + 默认供应商/1688货源
1688 货源池：浏览 1100+ 真实采集商品 → 一键/批量建档为内部 SKU
```

## 演示与验收材料

- `docs/演示流程脚本.md` — 录屏用的分步操作脚本（角色、操作、预期结果）
- `docs/视频讲解要点.md` — 视频开场/架构/演示亮点/收尾话术
- `docs/数据库设计.md` — 19 张表与追溯链说明

## 说明

- 1688 下单为模拟实现（`MockPlatform1688Client`），「同步订单」后视为已支付；接口按真实 1688 开放平台形态设计，日后可替换实现类。
- 商品、供应商、价格、图片均来自 1688 真实采集；库存、断货时间等为演示自备业务数据。
- 敏感文件（`1688_cookie.txt`、`application-local.yml`）与采集原始数据均已在 `.gitignore` 中忽略。
