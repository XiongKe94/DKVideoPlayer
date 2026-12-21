# ijkplayer：native 层通过 JNI 反射访问这些类的字段 / 方法（@CalledByNative / @AccessedByNative），不能被混淆或移除
-keep class tv.danmaku.ijk.media.player.** { *; }
-dontwarn tv.danmaku.ijk.media.player.**
