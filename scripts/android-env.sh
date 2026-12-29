AIRQS_DEPS=${AIRQS_DEPS:-/Volumes/silly/airqs-deps}
export AIRQS_DEPS
export ANDROID_HOME="$AIRQS_DEPS/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME="$AIRQS_DEPS/gradle-home"
export ANDROID_USER_HOME="$AIRQS_DEPS/android-user-home"
mkdir -p "$GRADLE_USER_HOME" "$ANDROID_USER_HOME"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
