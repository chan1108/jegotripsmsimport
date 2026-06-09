# 无忧行短信导入

把无忧行（JegoTrip）加密 Realm 数据库里的短信记录导入到 Android 本机短信库。

这个项目是一个原生 Android Java 工具应用。它不是完整短信客户端，只是在导入期间临时声明为默认短信应用，以获得 Android 系统允许第三方应用写入短信数据库所需的权限。

## 功能

- 选择并读取 `encrypted_<用户ID>.realm` 文件。
- 按文件名中的用户 ID 推导 Realm 加密密钥。
- 解密并读取 Realm 中的 `MessageLog` 记录。
- 写入前预览短信，默认展示前 50 条记录和可导入统计。
- 导入全部可导入记录到系统短信收件箱。
- 导入前检查现有短信，跳过重复记录。
- 对中国大陆短信号码和服务号码做基础规范化。
- 在导入失败、Realm 版本不兼容、文件名不符合要求时给出明确错误提示。

## 使用流程

1. 备份当前手机短信。这个工具会写入系统短信库，建议先用系统或第三方工具做好备份。
2. 准备无忧行导出的 Realm 文件。导出的文件名默认符合应用要求，请保持原文件名，不要手动重命名。

   ```text
   encrypted_<用户ID>.realm
   ```

   文件名示例：

   ```text
   encrypted_12345678.realm
   ```

3. 安装并打开应用。
4. 点击“选择无忧行 Realm 文件”，选择上面的 Realm 文件。
5. 点击“预览短信”，确认解密结果和短信内容。
6. 点击“设为默认短信应用”。Android 只允许默认短信应用写入系统短信库。
7. 授予短信相关权限，然后点击“导入本机短信”。
8. 导入完成后，到系统设置里把默认短信应用切回原来的短信应用。

## 构建

环境要求：

- Android Studio 或 Android SDK
- JDK 17
- Gradle Wrapper 会自动使用 Gradle 8.7
- Android Gradle Plugin 8.5.2
- `compileSdk` / `targetSdk`: 35
- `minSdk`: 23

运行单元测试：

```bash
./gradlew testDebugUnitTest
```

构建 Debug APK：

```bash
./gradlew assembleDebug
```

安装到已连接设备：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 数据映射

Realm 读取逻辑位于 `app/src/main/java/com/chan/jegotripsmsimport/realm/`。

当前实现读取 Realm 中的 `MessageLog` 表，并使用以下字段生成短信记录：

- `_id`
- `messageId`
- `messageType`
- `text`
- `userId`
- `displayName`
- `time`
- `read`

短信写入逻辑位于 `app/src/main/java/com/chan/jegotripsmsimport/sms/`。

导入时会：

- 跳过正文为空、地址无效或时间无效的记录。
- 将记录写为 Android 短信收件箱消息。
- 使用地址、时间、正文和短信类型识别重复记录。
- 优先批量写入，失败时退回逐条写入。

## 权限说明

应用声明了 Android 默认短信应用所需的 SMS 相关权限和组件，包括：

- `READ_SMS`
- `WRITE_SMS`
- `RECEIVE_SMS`
- `SEND_SMS`
- `READ_PHONE_STATE`
- SMS / MMS receiver
- respond-via-message service

这些声明是为了满足 Android 默认短信应用能力要求。应用的核心用途仍然是本地导入无忧行短信，不提供完整短信收发体验。

## 隐私与安全

- Realm 文件只在本机读取。
- 选中的 Realm 文件会复制到应用缓存目录用于解密读取。
- 应用没有网络权限，也不上传短信内容。
- 导入完成后建议切回原来的默认短信应用。
- 发布或提交 issue 时不要上传包含真实短信内容的 Realm 文件、截图或日志。

## 兼容性限制

- 只支持符合当前字段结构的无忧行 Realm 数据库。
- 文件名必须包含用户 ID，格式为 `encrypted_<用户ID>.realm`。
- 内置 Realm 引擎版本为 `io.realm:realm-android-library:10.19.0`。旧 Realm 文件、Realm 文件格式版本、设备 CPU 架构或 Android 模拟器页大小都可能影响读取。
- 如果在 16KB 页大小模拟器上遇到 Realm 原生库或文件版本错误，可以尝试 4KB 页大小模拟器或真实 Android 设备。
- 这个工具面向个人数据迁移和恢复场景，请先备份短信再导入。

## 项目结构

```text
app/src/main/java/com/chan/jegotripsmsimport/
├── MainActivity.java              # 原生 Android 界面和导入流程编排
├── realm/                         # Realm 文件选择、密钥推导和 MessageLog 读取
└── sms/                           # 短信预览、号码规范化、去重和系统短信写入

app/src/test/java/com/chan/jegotripsmsimport/
├── realm/                         # Realm 文件名和密钥推导测试
└── sms/                           # 短信映射、预览、批处理、去重和清理测试
```

## 开发备注

- Debug 构建包含 `ClearSmsDatabaseReceiver`，用于本地调试清理测试短信数据。
- `local.properties` 和本机 JDK / SDK 路径应保持为本地配置，不应作为跨机器配置依赖。

## License

Apache License 2.0. See `LICENSE`.
