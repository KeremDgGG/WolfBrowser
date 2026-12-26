-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class org.mozilla.geckoview.** { *; }
-keep interface org.mozilla.geckoview.** { *; }
-keep class org.mozilla.gecko.** { *; }
-keep interface org.mozilla.gecko.** { *; }
-keep class com.wolfbrowser.app.browser.ExtensionManager** { *; }
-dontwarn org.mozilla.**
# WolfBrowser GeckoView WebExtension PromptDelegate & R8 safety
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class org.mozilla.geckoview.WebExtension$PermissionPromptResponse { *; }
-keep class org.mozilla.geckoview.WebExtension$PermissionPromptResponse$** { *; }
-keep interface org.mozilla.geckoview.WebExtensionController$PromptDelegate { *; }
-keep class org.mozilla.geckoview.AllowOrDeny { *; }
-keep class org.mozilla.geckoview.GeckoView { *; }
# WolfBrowser GeckoSession PromptDelegate & ContentDelegate R8 safety
-keep class org.mozilla.geckoview.GeckoSession$PromptDelegate { *; }
-keep class org.mozilla.geckoview.GeckoSession$PromptDelegate$** { *; }
-keep class org.mozilla.geckoview.GeckoSession$ContentDelegate { *; }
