# Add project specific ProGuard rules here.

# Keep the no-args constructor of the deserialized class
-keepclassmembers class com.skylake.skytv.jgorunner.ui.tvhome.Channel {
  <init>(...);
}

-keepclassmembers class com.skylake.skytv.jgorunner.ui.tvhome.ChannelResponse {
  <init>(...);
}

-keepclassmembers class com.skylake.skytv.jgorunner.ui.tvhome.EpgProgram {
  <init>(...);
}

-keepclassmembers class com.skylake.skytv.jgorunner.ui.tvhome.EpgResponse {
  <init>(...);
}

-keepclassmembers class com.skylake.skytv.jgorunner.activities.ChannelInfo {
  <init>(...);
}

-keep class com.skylake.skytv.jgorunner.ui.tvhome.Channel
-keep class com.skylake.skytv.jgorunner.ui.tvhome.ChannelResponse
-keep class com.skylake.skytv.jgorunner.ui.tvhome.EpgProgram
-keep class com.skylake.skytv.jgorunner.ui.tvhome.EpgResponse
-keep class com.skylake.skytv.jgorunner.activities.ChannelInfo

-keep class com.skylake.skytv.jgorunner.data.** { *; }
