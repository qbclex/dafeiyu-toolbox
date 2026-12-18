# R8 规则（大肥鱼工具箱）
# 说明：本项目是按功能重写的重建工程，类之间大量跨包直接引用，
# 不依赖反射注册表；这里只保留入口与可能被动态访问的少数点。

# 入口
-keep class com.dafeiyu.toolsapp.MainActivity { *; }

# 重建代码暂不做类名裁剪（体量小，风险高：跨类直接引用 + Compose 生成代码）
-keep class com.dafeiyu.toolsapp.** { *; }

# Compose / Kotlin 元数据
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.**

# Legado 书源引擎：Rhino 通过反射调用 java.* 桥接对象，JsonPath 使用反射访问字段
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**
-keep class com.jayway.jsonpath.** { *; }
-dontwarn com.jayway.jsonpath.**
-dontwarn net.minidev.**
-dontwarn org.objectweb.asm.**
-dontwarn org.slf4j.**

# 媒体与图片库自带 consumer rules，这里只兜底可选依赖
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.apache.commons.**
-dontwarn com.google.android.gms.**
-dontwarn com.amap.api.**
-dontwarn com.baidu.**
