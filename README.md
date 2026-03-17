# 吉他调音器 Android App

这是一个使用 Kotlin 编写的安卓吉他调音器示例：

- 读取麦克风音频（`RECORD_AUDIO`）
- 使用简化 YIN 算法检测主频
- 自动匹配标准吉他 6 根弦（E A D G B E）
- 显示当前频率、相对目标弦的 cents 偏差和调音建议

## 运行

1. 用 Android Studio 打开项目目录。
2. 同步 Gradle。
3. 连接真机（建议）并授予麦克风权限。
4. 拨动琴弦进行调音。
