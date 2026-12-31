# 艺启 YIQI（Together）· 项目长期记忆

> 儿童艺术教育平台。五端 + 单一 Node 后端。仓库根 `/Users/zhouqinkai/Developer/Together`
> 最后整理：2026-12-31（已去重精简；历史细节见 `.workbuddy/memory/2026-12-*.md` 日志）

## 一、布局与技术栈

```
Together/
├── 配置清单.md、backup_*.sql、delete_seed_data_20260928.sql、run-android.sh
├── TogetherCode/
│   ├── Together_api/          # 后端（唯一业务中心），源码 src/
│   ├── Together_ios/Together_ios/   # ✅ iOS 真实源码（外层是工程容器）
│   ├── Together_android/      # Android，Kotlin + Compose
│   ├── Together-miniprogram/  # Taro + TS
│   ├── Together_admin-web/    # Vue3 + Vite + Element Plus
│   ├── Together-icons/        # 统一图标资源层（见 §四）
│   └── 线下资金模式改造方案.md 等文档
├── TogetherPr/                # 设计资产（原型 + 设计系统 + 8屏评审）
└── .workbuddy/、.joycode/      # 项目数据，勿删
```

| 端 | 技术栈 | 定位 |
|---|---|---|
| 后端 | Node / Express 5 / Sequelize / MySQL 8.4 / Redis 7 / ws | `/v1`（App+小程序）、`/admin`（平台）、`/studio`（工作室后台） |
| iOS | Swift 6 / UIKit / CocoaPods / iOS 15+ | 全功能主端，家长+老师+工作室三角色 |
| Android | Kotlin / Compose / MVVM / Retrofit / DataStore | 与 iOS 模块对齐的全功能端 |
| 小程序 | Taro + TS | 轻量获客：浏览/报名/凭证/分享落地 |
| Web | Vue3 + Vite + Element Plus | B 端：工作室经营 + 平台治理 |

- 报名闭环（浏览→报名→待收款→线下付款凭证→工作室确认→课时到账）三端共用 `/v1`；分销：发帖/课程 → 小程序码 → 落地 → 引导下载 App
- iOS 工程是 **`PBXFileSystemSynchronizedRootGroup`**：新增 .swift / xcassets 自动进 target，不要改 pbxproj

## 二、线下资金模式（定稿，最高优先级）

- 唯一口径 `TogetherCode/线下资金模式改造方案.md`（2026-09-22，8 条决策）。定位 **SaaS 课时 & 学员档案工具**，平台不碰资金：App 内不支付、不唤起付款、不展示收款码；只做「台账 + 凭证 + 双方手动确认」
- ① 订单来源 A 家长自助 + B 工作室 Web 手动建单（限联系人库孩子）；② 无部分收款，`orders.status 0待收款/1已收款/2已取消`；③ 线上转账必传凭证图，现金免；④ 佣金工作室审核+线下打款+凭证；⑤ 待收款不自动取消；⑥ 无自动确认，凭证永久保留；⑦ 旧在线支付代码物理删除；⑧ SaaS 订阅仅预留
- 状态：`payments 0待确认/1已确认/2已驳回`（`voucher_images` JSON）、`refunds 0待审/1待家长确认/2驳回/3已退款`（**家长点「确认收到」才扣课时**）、`withdrawals 1申请/2待确认/3已到账/4驳回`、`commission_records 1待结算/2已到账`
- ⚠️ 金额单位：orders / payments / refunds 用**分**；wallet / withdrawal / commission_record 用**元**
- 红线文案：不用「立即支付/去付款/充值/收款码」，改「我要报名/线下付款/上传付款凭证/确认收款/确认收到」
- ⚠️ 根 `配置清单.md` 与 `TogetherCode/上线配置清单.md` 仍留微信支付条目，与定稿冲突，以改造方案为准

## 三、后端与本机环境

- 启动：`cd TogetherCode/Together_api && docker compose up -d --build` → `http://localhost:3001/v1/health`（容器内 3000）；compose **内联 env，无需 .env**；源码 volume 挂载 + nodemon；启动跑 migration + `db:seed:demo`
- Docker MySQL：`root/123456`、库 `together`（旧记忆 `123456` 已失效，别再用）。演示账号：`13800000000/123456`（家长+工作室 roles=[1,3]）、老师 `13800000004`、平台 `platform_admin/123456`、工作室后台 `studio_owner_1/123456`；App 验证码固定 **`1234`**（`authStore.js:145`）
- ⚠️ 模型/迁移漂移：新增 `src/migrations/20261013100002-sync-models-to-schema.js`（非 production 时 `sequelize.sync({alter:true})` 兜底）、`...100003-drop-auth-code-phone-fk.js`（删历史残留外键，修未注册手机号发码 500）。后续应补正式 migration 并清理 `pay_password_hash` / `POST /v1/me/pay-password`
- 响应统一 `ok()/fail(res, httpStatus, code, msg)`；入口 `src/server.js`
- 路由角色：`/admin/*` 后台令牌；`/studio/*` 工作室后台令牌（`requireBackofficeAuth`）；`/v1/teacher/*` 老师 App；`/v1/children|orders|leave` 家长 App；`/v1/studio/*` 工作室 App（JWT requireAuth + requireRole）——**两套令牌不可混用**
- `PAY_METHODS = cash|wechat|alipay|bank|qrcode|other`（无 `transfer`）；退款 `approve` 必须同时传 `refund_method` + 线上凭证
- 取 App token：`POST /v1/auth/login-password` → `POST /v1/auth/role/switch {role:3}` 拿新 `access_token`
- 接口加密 RSA-OAEP + AES-256-GCM（头 `X-Enc-Key/Nonce/Timestamp`，±5min）；GET/上传/WS 豁免；四端已接，上线只需开关置 true；密钥 `config/api_enc_*.pem` 已 gitignore
- 本机 API 地址：iOS 模拟器 `127.0.0.1:3001`、Android 模拟器 `10.0.2.2:3001`、真机 Mac 局域网 IP（当前 `192.168.1.3`，会漂移）、小程序开发者工具 `127.0.0.1:3001/v1`；各有 customBaseUrl / `UserDefaults["custom_base_url"]` 覆盖。曾提 `qkmac-mini.local` mDNS 方案，未实施
- seeder：`db:seed:demo`（启动自动）、`db:seed:overview`（兰亭书画演示数据，含班级/排课）、`db:seed:teacher`、`db:seed:studio-admin` 需补跑
- 根 `.gitignore` 已加（`**/node_modules/`、`Pods/`、`build/`、`.gradle/`、`.idea/`、`local.properties`、`.env` 等）；git 提交信息统一 "update"

## 四、设计系统 v2 与统一图标

- 「温暖手作 v2」：底 `#FAF7F1`、主色深松绿 `#2F5D45`、木色 `#A87A3E`、陶土橙 `#C15F2C`；标题 Noto Serif SC，正文 Noto Sans SC；大圆角（卡 16/按钮 12）+ 双层暖阴影；线性 SVG 图标，**禁用 emoji**。资产 `TogetherPr/YIQI设计系统v2.md`、`app-prototype.html`（UAT 基准）
- iOS `Core/Design/Theme.swift` + Android `core/design/AppColors.kt|AppTheme.kt|AppTypography.kt` 已同步 22 个 token（旧亮绿 `#14A640` 清零）。⚠️ `Theme.Spacing.m = 12`，16pt 边距用 `Spacing.l`
- **Kubai Icons 统一资源层**（2026-12-30）：唯一真源 `TogetherCode/Together-icons/kubai-line-manifest.json` + 零依赖 `generate.js` + 114 个源 SVG（`kubai-icons-static@0.39.1/svg-line`，MIT，LICENSE/THIRD-PARTY-NOTICES 已入库）。重生成 `node generate.js`，换源 `--src <svg-line 目录>`
  - 产物：iOS `Assets.xcassets/KubaiIcons/ki_*.imageset` + `Core/Design/KubaiIcon.swift`；Android `res/drawable/ki_*.xml` + `core/design/KubaiIcon.kt`；两端资源名恒为 `ki_<name>`（`-`→`_`，114/114 一致），`iosSymbols`(51)/`materialIcons`(60) 是迁移映射
  - 渲染：24×24、stroke 1.5、圆头圆角；宅 `defs/mask/g` 统一剥离；`currentColor` → iOS `#000000` + template 渲染、Android `#FF2B2621`（Compose `Icon(tint=)` 覆盖）
  - ⚠️ 资源层已就绪，两端业务代码**已全量替换**为 Kubai 图标（iOS ~50 个文件、Android ~120 处调用）；迁移映射 `iosSymbols`/`materialIcons` 仅作回溯参考。Android 注意 `Icon(painter = KubaiIcons.painter(...))`，不能用 `imageVector =`

## 五、角色体系与认证

- 1 家长 / 2 老师 / 3 工作室；`user_roles` 记已开通；`POST /auth/role/switch` 重发 token
- 入驻：App `StudioAuthViewController` → `POST /auth/role/apply` → `studio_applications`（0 待审/1 通过/2 驳回）；查询 `GET /auth/role/apply/:role`；Web `PUT /admin/reviews/:id` 审核 → 写 `studio_profiles` + `user_roles(3)` + `ensureStudioOwnerAccount` 开后台号 + 发 `cert` 通知
- ⚠️ **Web 后台账号独立体系** `admin_accounts`（username + bcrypt），与 C 端 `users`（手机号）不通用。审核通过时自动开号（username＝主理人手机号、初始密码 `123456`，幂等）；历史工作室用 `npm run db:seed:studio-admin` 补号
- ⚠️ **切换身份弹窗数据源铁律**：`RoleSwitchSheet` 四态完全由调用方 `roles` 决定 → 必须传 `/auth/me` 的 `roles`，不能用 `/v1/teacher/mine`、`/v1/studio/mine`（无 roles）。三端统一 `mineProfile?.roles ?? (userRole > 1 ? [1, userRole] : [1])`；`showRoleSheet()` 先拉 `/auth/me`。三端 `handleNeedAuth` 均有 `approved → switchRole(role)` 分支
- ⚠️ **切角色必须换 token**：`/v1/studio/*` 有 `requireRole(3)`，只改 `TokenManager.userRole` 不够（旧 JWT role 不符 → 403）

## 六、工作室端（App）与关键接口

- Tab：概览 / 广场 / ➕发布 / 消息 / 我的；课程/学员/老师管理、退款审核收进「我的」菜单（共用 `Core/Components/MineMenuCardView.swift`）；push 二级页由 `BaseNavigationController` 隐藏 tabbar
- ⚠️ `POST /v1/teacher/posts` 受顶部 `requireRole(2)` 约束，**role=3 会 403** → 工作室发布走通用 `POST /v1/posts`
- `GET /v1/studio/overview`：`revenue` + `stats` + `todos` + `dynamic.headline`。⚠️ 金额单位坑：接口统一返「分」，但 `orders.paid_amount`/`settlements.payable_amount`/`courses.price` 是分，`wallets.balance`/`commission_records.amount` 是元（×100 对齐）。`dynamic.headline` 用真实数据拼装，**不要用 posts 正文**
- `GET /v1/studio/students`：`summary{all,renew,new}` 恒按全量统计（不受 filter/q 影响）；待续费＝总剩余课时 ≤ 3；本月新增＝**最早一笔订单的 `paid_at`** 落在本月（不能用 `created_at`）；底层共用 `loadStudioStudentRows(studioId, query)`。详情 `GET /v1/studio/students/:id`
- 帖子位置：`posts.latitude/longitude/location_name`；`listPlaza`/`listFeed` 支持 `sort=near` + `lat/lng`（haversine）；iOS `LocationManager.swift` 等
- 演示数据 `api/src/seeders/studio-overview-demo.js`（幂等）：兰亭书画是运行时注册的，全新库需补建 `studio_profiles`/`user_roles(3)`/`studio_applications` 再跑该脚本

## 七、编译与验证

- **Android**（本机 PATH 已有 `java` 17；若报找不到 Java，用 Studio 自带 JBR）：
  ```bash
cd /Users/zhouqinkai/Developer/Together/TogetherCode/Together_android
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew assembleDebug --no-daemon   # 或 ./gradlew installDebug
```
  - `gradle-wrapper.properties` 已切到本机已有缓存的 `gradle-8.7-bin.zip`（原阿里云 8.9 下载卡死）
  - AVD `Medium_Phone_API_35`；`adb install -r app/build/outputs/apk/debug/app-debug.apk`；启动前等 `getprop sys.boot_completed=1`；一键脚本仓库根 `run-android.sh`
- **iOS**：`cd TogetherCode/Together_ios && xcodebuild -workspace Together_ios.xcworkspace -scheme Together_ios -destination 'generic/platform=iOS Simulator' -configuration Debug -derivedDataPath /tmp/yiqi-icons-build build`；BundleId `ymjr.com.Together-ios`；沙箱末尾 shell 非 0 常因 keychain 写被拦，**以 `** BUILD SUCCEEDED **` 为准**；一键脚本 `rebuild.sh`
- 预览需登录态/角色时用 `--preview-*` 启动参数临时强切，**验证后必须删净并重新干净编译**
- 完整流程与踩坑见 skill `ios-simulator-preview-verify`；间距对不上先 NSLog 打数值，像素扫描只用来复核

## 八、踩坑清单

- `LocationManager`：`locationManagerDidChangeAuthorization` 里禁止包闭包再调 `self?.pending`（与 `didUpdateLocations` 无限递归 → 栈溢出）
- 两侧 UILabel 抢宽度：给不可截断的一侧设 `setContentCompressionResistancePriority(.required, for: .horizontal)`
- UIKit 布局其余（SnapKit 跨层级崩溃、sectionHeaderTopPadding、cell 高度欠定塌缩、定位别用不等式、自定义初始化器 cell 不能 register、卡片别在 cell 间搬移）见 skill `ios-simulator-preview-verify`
- 沙箱 Bash 里 `grep` 常返回空 → 改用 Grep 工具；查 MySQL 中文需 `--default-character-set=utf8mb4`
- 仍存缺陷：`uploadPhotosIfNeeded` 失败静默返回空数组 → 提交被「请至少上传1张照片」拦截却无真实原因；小程序 `npm run build:weapp` 被 Taro 4.1.9 / SWC / enhanced-resolve 依赖冲突卡住
