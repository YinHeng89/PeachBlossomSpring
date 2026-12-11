# 隐私通讯录 (PeachBlossomSpring)

[![Android](https://img.shields.io/badge/Android-13%2B-green.svg)](https://developer.android.com)
[![API](https://img.shields.io/badge/API-33%2B-brightgreen.svg)](https://android-arsenal.com/api?level=33)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

一款注重隐私保护的 Android 通讯录应用，通过悬浮窗在来电时显示联系人信息，数据完全独立于系统通讯录。

## ✨ 功能特性

- 🔒 **隐私保护** - 联系人数据完全独立，不与系统通讯录同步
- 📞 **来电显示** - 来电时自动弹出悬浮窗显示联系人姓名或号码
- 📥 **VCF 导入** - 支持从 VCF 文件批量导入联系人，自动去重
- ➕ **手动添加** - 简单直观的联系人添加界面
- 📱 **快速拨号** - 点击联系人即可快速拨打电话
- 🎨 **Material Design** - 采用 Google Material Design 设计规范

## 📱 截图

*待添加应用截图*

## 🔧 技术架构

### 核心组件
- **CallService** - 监听电话状态，响应来电事件
- **FloatingWindowService** - 管理悬浮窗显示和内容更新
- **DBHelper** - SQLite 数据库管理，存储联系人信息
- **VCFParser** - 解析 VCF 格式文件，支持 Quoted-Printable 编码

### 技术栈
- **开发语言**: Java 8
- **最低 API**: Android 13 (API 33)
- **目标 API**: Android 14 (API 34)
- **构建工具**: Gradle 8.2.2 (Kotlin DSL)
- **架构组件**: 
  - Navigation Component (导航)
  - View Binding (视图绑定)
  - Material Components (UI 组件)
- **第三方库**: 
  - Apache Commons Codec 1.15 (VCF 解析)

## 🚀 构建与运行

### 环境要求
- Android Studio Hedgehog | 2023.1.1 或更高版本
- JDK 8 或更高版本
- Android SDK API 33+

### 构建命令
```powershell
# 构建 Debug 版本
.\gradlew assembleDebug

# 构建 Release 版本
.\gradlew assembleRelease

# 安装到设备
.\gradlew installDebug
```

### 权限说明
应用需要以下权限才能正常工作：
- `READ_PHONE_STATE` - 读取电话状态以监听来电
- `READ_CALL_LOG` - 读取通话记录
- `SYSTEM_ALERT_WINDOW` - 显示悬浮窗
- `POST_NOTIFICATIONS` - Android 13+ 显示前台服务通知
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` - Android 14+ 前台服务声明

## ✅ 验证状态

项目已完成收尾，并经三轮代码审查：

| 审查轮次 | 重点 | 结论 |
| --- | --- | --- |
| 第一轮 | 编译期正确性：API 级别、方法签名、权限/Manifest 一致性、资源引用、依赖覆盖 | 通过 |
| 第二轮 | 运行时逻辑：服务生命周期、线程竞态、ViewModel 作用域、内存泄漏 | 通过 |
| 第三轮 | 功能边界：空文件导入提示、后台回调 Toast 的 Context、文档准确性 | 发现问题并已修复 |

静态检验覆盖 34 个 XML 与 20 个 Java 文件：XML 合法、资源引用一致、括号平衡、import 完整。
> ⚠️ 按开发约定，本次收尾**未执行编译**。首次构建请使用 Android Studio Hedgehog+ 或执行 `./gradlew assembleDebug` 验证。

## 📋 待办事项 (TODO)

### ✅ 已完成 - 稳定性与兼容性
- [x] 替换已弃用的 PhoneStateListener 为 TelephonyCallback（来电号码由 PHONE_STATE 系统广播补充）
- [x] Cursor 列索引统一改用 getColumnIndexOrThrow
- [x] 替换已弃用的 Display.getHeight() 为 WindowMetrics
- [x] CallService / FloatingWindowService 增加 onDestroy 清理监听、视图与数据库连接
- [x] 移除不必要的 db.close()，连接交由 SQLiteOpenHelper 生命周期统一管理
- [x] 数据库操作全部移至后台线程，结果切回主线程更新 UI
- [x] 添加运行时权限请求（电话状态 / 通话记录 / 通知）与悬浮窗权限引导

### ✅ 已完成 - 用户体验
- [x] 服务改为前台服务并添加常驻通知
- [x] AndroidManifest 声明 `foregroundServiceType="specialUse"` 及对应权限
- [x] 异常处理改为 Log 记录 + 用户友好的 Toast 提示

### ✅ 已完成 - 代码质量
- [x] 联系人模块使用共享 ViewModel + LiveData，移除 MainActivity.recreate()
- [x] 硬编码字符串提取到 strings.xml（并修复一处非法 XML 注释）
- [x] 为 VCFParser / Contact / DBHelper 添加单元测试

### ⏸️ 暂缓（架构演进，需单独排期）
- [ ] 迁移 Room：当前为单表小数据量，SQLiteOpenHelper 已满足需求；Room 需引入注解处理器与迁移策略，收益有限
- [ ] 收藏夹 / 关于页 ViewModel 重构：两页目前为占位内容，暂无重构收益

## 🐛 已知限制

1. **来电号码来源** - TelephonyCallback 不提供号码参数，改为监听 `PHONE_STATE` 广播获取；部分定制 ROM 可能不发送该广播，此时显示"未知号码"
2. **悬浮窗权限** - 必须由用户在系统设置中手动授予，应用仅做一次跳转引导
3. **前台服务保活** - 前台服务不能保证所有厂商 ROM 上进程永不被回收

## 📖 使用说明

1. **首次启动** - 应用会请求必要的权限，请全部允许
2. **导入联系人** - 点击菜单中的"导入联系人"选择 VCF 文件
3. **添加联系人** - 点击右下角的 + 按钮手动添加
4. **来电显示** - 当有来电时，会自动显示悬浮窗
5. **快速拨号** - 在联系人列表中点击联系人即可拨打电话

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request！

### 开发规范
- 代码使用 Java 编写（非 Kotlin）
- 中文注释说明业务逻辑
- 遵循 Android 官方开发规范
- 提交前确保代码编译通过

## 📄 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE](LICENSE) 文件了解详情

## 📧 联系方式

如有问题或建议，请通过 Issue 反馈。

---

**注意**: 本应用仅供学习交流使用，请遵守当地法律法规。
