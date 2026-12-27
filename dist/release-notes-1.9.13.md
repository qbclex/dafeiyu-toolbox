# 大肥鱼工具箱 1.9.13：安装包瘦身（37.2 MB → 18.3 MB）

## 更新内容

参照暮光工具箱 4.1.2.1（18.31 MB）做了一次针对性瘦身，在**不删减任何功能、不降低可见画质**的前提下，把安装包从 37.18 MB 压到 18.27 MB，比暮光还略小：

- **肥鱼小屋 3D 模型（16.57 MB → 2.42 MB）**：
  - 对 `whale_girl.glb` 做重复几何/材质去重、纹理 PNG → WebP（`EXT_texture_webp`）、几何与动画 meshopt 量化压缩（`EXT_meshopt_compression` + `KHR_mesh_quantization`），骨骼与 4 段动画完整保留；
  - 内嵌轻量 meshopt 解码器（29 KB，纯本地离线解码），加载器自动识别压缩模型，失败仍回退程序化角色；
  - 挂画 `character_art.png` 转 WebP（2.89 MB → 0.23 MB）。
- **应用图片资源转 WebP**：`dafeiyu_girl`、`dafeiyu_girl_face`、`dafeiyu_mascot`、`dafeiyu_qq_group`、`ic_launcher_whale_fg` 五张 PNG 转为同名 WebP，资源名和代码引用不变，res 目录从 2.51 MB 降到 0.75 MB。
- **打包配置**：将 `glb` 从 `noCompress` 移出，允许打包时再压缩。

## 体积对比

| 组成 | 1.9.12 | 1.9.13 | 暮光 4.1.2.1 |
|---|---:|---:|---:|
| 总计 | 37.18 MB | **18.27 MB** | 18.31 MB |
| assets | 26.83 MB | 9.68 MB | 4.87 MB |
| res | 2.51 MB | 0.75 MB | 0.63 MB |
| dex（代码） | 6.29 MB | 6.29 MB | 11.31 MB |

## 版本信息

- versionName：1.9.13
- versionCode：45
- 覆盖安装即可，保留原有数据与设置；3D 小屋、首页头像、影视与音乐界面均已实测无异常。

## 安装包

- 文件：`dafeiyu-toolbox-1.9.13.apk`（19,148,098 字节）
- SHA-256：`7df6da7ea0194e75f6eed90b67e340e263c52d9db5835c4bb09e7c047d681744`
- 说明：本版 APK 由 GitHub Actions 构建机使用同一源码与正式签名构建并直接上传，包名、版本、签名与功能均与 1.9.13 / versionCode 45 一致。
