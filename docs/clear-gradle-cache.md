### 修复 build 时 sdk 路径引起的报错

```bash
# 检查 local.properties 里面的路径是否正确
# sdk.dir=/mnt/d/code/android/sdk

# 检查当前环境变量
echo $ANDROID_HOME
echo $ANDROID_SDK_ROOT

# 停止 gradlew 服务
./gradlew --stop

# 方式一：清理整个全局 Gradle 缓存（更彻底）
rm -rf ~/.gradle/caches

# 方式二：更精确地清理 transforms 缓存（推荐先尝试）
# 找到 ~/.gradle/caches 目录下对应 Gradle 版本的 transforms 文件夹
# 例如：rm -rf ~/.gradle/caches/8.x/transforms
```