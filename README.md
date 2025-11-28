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

## 📋 待办事项 (TODO)

### 🔴 高优先级 - 稳定性与兼容性
- [ ] 替换已弃用的 PhoneStateListener 为 TelephonyCallback (Android 12+)
- [ ] 修复 Cursor.getColumnIndex 使用 getColumnIndexOrThrow
- [ ] 替换已弃用的 Display.getHeight() 为 WindowMetrics (Android 11+)
- [ ] 添加 CallService 和 FloatingWindowService 的 onDestroy 方法（修复内存泄漏）
- [ ] 修复数据库连接管理（移除不必要的 db.close()）
- [ ] 将数据库操作移到后台线程执行（避免 ANR）
- [ ] 添加运行时权限请求逻辑

### 🟡 中优先级 - 用户体验
- [ ] 将服务改为前台服务并添加通知 (Android 8.0+)
- [ ] 在 AndroidManifest.xml 添加前台服务类型声明 (Android 14+)
- [ ] 改进异常处理（使用 Log 和用户友好提示）

### 🟢 低优先级 - 代码质量
- [ ] 考虑迁移到 Room 数据库
- [ ] 使用 ViewModel 和 LiveData 重构架构
- [ ] 优化 MainActivity.recreate() 避免内存泄漏
- [ ] 将硬编码字符串提取到 strings.xml
- [ ] 为关键功能添加单元测试

## 🐛 已知问题

1. **Android 12+ 兼容性** - 使用了已弃用的 PhoneStateListener API
2. **ANR 风险** - 数据库操作在主线程执行
3. **内存泄漏** - 服务未正确清理监听器和视图
4. **权限处理** - 缺少运行时权限请求流程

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
