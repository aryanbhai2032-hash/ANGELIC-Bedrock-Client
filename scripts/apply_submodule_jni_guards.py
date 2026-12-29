#!/usr/bin/env python3
"""Apply ANGELIC's minimal JNI pending-exception guards to C++ submodules.

Idempotent: safe to run on both fresh upstream submodule checkouts (CI)
and already-patched local working trees.
"""
from pathlib import Path
import sys


def patch_file(path: Path, old: str, new: str, marker: str) -> None:
    if not path.is_file():
        raise FileNotFoundError(f"Missing expected submodule file: {path}")
    text = path.read_text(encoding="utf-8")
    if marker in text:
        print(f"ALREADY_PATCHED: {path}")
        return
    if old not in text:
        raise ValueError(f"Expected upstream snippet not found in {path}")
    if text.count(old) != 1:
        raise ValueError(f"Expected unique snippet match in {path}, got {text.count(old)}")
    path.write_text(text.replace(old, new, 1), encoding="utf-8")
    print(f"PATCHED: {path}")


def main() -> None:
    root = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()

    patch_file(
        root / "app/src/main/cpp/preloader/src/pl/runtime/JavaRuntime.cpp",
        old="""  bool success = false;
  jclass activityClass = env->GetObjectClass(g_activity);
  jstring serviceName = env->NewStringUTF("clipboard");
  jobject manager = nullptr;
  if (activityClass && serviceName) {
    jmethodID getSystemService = env->GetMethodID(
        activityClass, "getSystemService", "(Ljava/lang/String;)Ljava/lang/Object;");
    if (getSystemService) manager = env->CallObjectMethod(g_activity, getSystemService, serviceName);
  }

  jclass clipDataClass = env->FindClass("android/content/ClipData");
  jclass clipboardClass = env->FindClass("android/content/ClipboardManager");
  jstring label = env->NewStringUTF("");
  std::string value(text);
  jstring content = env->NewStringUTF(value.c_str());
  jobject clip = nullptr;
  if (manager && clipDataClass && label && content) {
    jmethodID newPlainText = env->GetStaticMethodID(
        clipDataClass, "newPlainText",
        "(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;");
    if (newPlainText) clip = env->CallStaticObjectMethod(clipDataClass, newPlainText, label, content);
  }
  if (manager && clipboardClass && clip) {
    jmethodID setPrimaryClip = env->GetMethodID(
        clipboardClass, "setPrimaryClip", "(Landroid/content/ClipData;)V");
    if (setPrimaryClip) {
      env->CallVoidMethod(manager, setPrimaryClip, clip);
      success = !env->ExceptionCheck();
    }
  }""",
        new="""  bool success = false;
  jclass activityClass = env->GetObjectClass(g_activity);
  jstring serviceName = env->ExceptionCheck() ? nullptr : env->NewStringUTF("clipboard");
  jobject manager = nullptr;
  if (activityClass && serviceName && !env->ExceptionCheck()) {
    jmethodID getSystemService = env->GetMethodID(
        activityClass, "getSystemService", "(Ljava/lang/String;)Ljava/lang/Object;");
    if (getSystemService && !env->ExceptionCheck()) {
      manager = env->CallObjectMethod(g_activity, getSystemService, serviceName);
    }
  }

  jclass clipDataClass = nullptr;
  jclass clipboardClass = nullptr;
  jstring label = nullptr;
  jstring content = nullptr;
  jobject clip = nullptr;
  if (manager && !env->ExceptionCheck()) {
    clipDataClass = env->FindClass("android/content/ClipData");
    clipboardClass = env->ExceptionCheck() ? nullptr : env->FindClass("android/content/ClipboardManager");
    label = env->ExceptionCheck() ? nullptr : env->NewStringUTF("");
    std::string value(text);
    content = env->ExceptionCheck() ? nullptr : env->NewStringUTF(value.c_str());
    if (clipDataClass && label && content && !env->ExceptionCheck()) {
      jmethodID newPlainText = env->GetStaticMethodID(
          clipDataClass, "newPlainText",
          "(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;");
      if (newPlainText && !env->ExceptionCheck()) {
        clip = env->CallStaticObjectMethod(clipDataClass, newPlainText, label, content);
      }
    }
  }
  if (manager && clipboardClass && clip && !env->ExceptionCheck()) {
    jmethodID setPrimaryClip = env->GetMethodID(
        clipboardClass, "setPrimaryClip", "(Landroid/content/ClipData;)V");
    if (setPrimaryClip && !env->ExceptionCheck()) {
      env->CallVoidMethod(manager, setPrimaryClip, clip);
      success = !env->ExceptionCheck();
    }
  }""",
        marker='jstring serviceName = env->ExceptionCheck() ? nullptr : env->NewStringUTF("clipboard");',
    )

    platform_cpp = root / "app/src/main/cpp/libHttpClient/Source/Platform/Android/PlatformComponents_Android.cpp"
    patch_file(
        platform_cpp,
        old="""    jniEnv->CallStaticVoidMethod(globalNetworkObserver, networkObserverInitialize, args->applicationContext);""",
        new="""    jniEnv->CallStaticVoidMethod(globalNetworkObserver, networkObserverInitialize, args->applicationContext);
    if (jniEnv->ExceptionCheck())
    {
        jniEnv->ExceptionClear();
        HC_TRACE_ERROR(HTTPCLIENT, "NetworkObserver.Initialize threw an exception");
    }""",
        marker='HC_TRACE_ERROR(HTTPCLIENT, "NetworkObserver.Initialize threw an exception");',
    )
    patch_file(
        platform_cpp,
        old="""    jmethodID networkObserverCleanup = jniEnv->GetStaticMethodID(m_networkObserverClass, "Cleanup", "(Landroid/content/Context;)V");
    if (networkObserverCleanup == nullptr)
    {
        HC_TRACE_ERROR(HTTPCLIENT, "Could not find NetworkObserver.Cleanup method");
    }
    jniEnv->CallStaticVoidMethod(m_networkObserverClass, networkObserverCleanup, m_applicationContext);

    if (jniEnv != nullptr)
    {
        jniEnv->DeleteGlobalRef(m_networkObserverClass);
        jniEnv->DeleteGlobalRef(m_httpRequestClass);
        jniEnv->DeleteGlobalRef(m_httpResponseClass);
    }""",
        new="""    if (jniEnv != nullptr)
    {
        jmethodID networkObserverCleanup = jniEnv->GetStaticMethodID(m_networkObserverClass, "Cleanup", "(Landroid/content/Context;)V");
        if (networkObserverCleanup == nullptr || jniEnv->ExceptionCheck())
        {
            if (jniEnv->ExceptionCheck())
            {
                jniEnv->ExceptionClear();
            }
            HC_TRACE_ERROR(HTTPCLIENT, "Could not find NetworkObserver.Cleanup method");
        }
        else
        {
            jniEnv->CallStaticVoidMethod(m_networkObserverClass, networkObserverCleanup, m_applicationContext);
            if (jniEnv->ExceptionCheck())
            {
                jniEnv->ExceptionClear();
                HC_TRACE_ERROR(HTTPCLIENT, "NetworkObserver.Cleanup threw an exception");
            }
        }

        jniEnv->DeleteGlobalRef(m_networkObserverClass);
        jniEnv->DeleteGlobalRef(m_httpRequestClass);
        jniEnv->DeleteGlobalRef(m_httpResponseClass);
    }""",
        marker='HC_TRACE_ERROR(HTTPCLIENT, "NetworkObserver.Cleanup threw an exception");',
    )


if __name__ == "__main__":
    main()
