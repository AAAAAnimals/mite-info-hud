# 构建与测试

需要 64 位 JDK 25，首次构建需联网获取 Gradle 与 Fabric / Minecraft 开发依赖。使用仓库附带的 Gradle Wrapper 9.7.1、Fabric Loom 1.18.3。

从 [MITE Releases](https://github.com/AAAAAnimals/26.3-MITE-Evolved/releases) 单独获取核心 JAR，放入 `libs/26.3-MITE-Evolved.jar`；不要把它提交到本仓库。它的许可独立于本 Mod。

从 [Config Center Releases](https://github.com/AAAAAnimals/mite-config-center/releases) 获取配置中心 JAR，放到 `libs/mite-config-center-1.0.0.jar`。可重命名下载文件；不要修改 JAR 内部内容。

Windows：

```powershell
.\gradlew.bat --no-daemon --max-workers=2 -Dorg.gradle.parallel=false build
```

Linux / macOS 使用 `sh ./gradlew`。如依赖不在默认位置，可传 `-PmiteJar=...` 或 `-PconfigCenterJar=...`（仅对应有该依赖的模块）。产物位于 `build/libs/`。

本次从原模块源码执行 Java 25 编译，核对类集合与现用 JAR 的代码指令、签名和资源；现有离线测试通过 2 项。公开 Gradle 导出配置未在全新环境执行完整构建，不宣称已验证全新环境构建成功；本轮未启动游戏。
