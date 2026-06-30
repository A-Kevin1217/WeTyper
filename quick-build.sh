#!/bin/bash

# WeTyper 快速打包脚本
# 无需交互，适合自动化构建

set -e

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m'

print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 检查是否在项目根目录
if [[ ! -f "build.gradle" ]] || [[ ! -f "settings.gradle" ]]; then
    print_error "请在WeTyper项目根目录下运行此脚本"
    exit 1
fi

if [[ -z "$JAVA_HOME" || ! -d "$JAVA_HOME" ]]; then
    if [[ -d "/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home" ]]; then
        export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"
        print_warning "JAVA_HOME 无效，已临时切换到: $JAVA_HOME"
    elif command -v /usr/libexec/java_home >/dev/null 2>&1; then
        export JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home)"
        print_warning "JAVA_HOME 无效，已临时切换到: $JAVA_HOME"
    fi
fi

if [[ -x "./gradlew" ]]; then
    GRADLE_CMD="./gradlew"
else
    GRADLE_CMD="gradle"
fi

print_info "开始快速打包..."

# 默认增量构建，避免磁盘空间紧张时 clean 后全量重建失败。
# 需要彻底清理时可手动运行: CLEAN_BUILD=1 ./quick-build.sh
if [[ "${CLEAN_BUILD:-0}" == "1" ]]; then
    "$GRADLE_CMD" clean assembleRelease
else
    "$GRADLE_CMD" assembleRelease
fi

# 检查构建结果
release_apk="app/build/outputs/apk/release/app-release.apk"
unsigned_apk="app/build/outputs/apk/release/app-release-unsigned.apk"
mapping_file="app/build/outputs/mapping/release/mapping.txt"
copied_apk=""

if [[ -f "$release_apk" || -f "$unsigned_apk" ]]; then
    print_success "构建完成！"

    if [[ -s "$mapping_file" ]]; then
        print_success "R8 混淆已启用，mapping 文件: $mapping_file"
    else
        print_error "未找到 R8 mapping 文件，当前包可能没有混淆"
        exit 1
    fi
    
    # 复制到release目录
    mkdir -p release
    if [[ -f "$release_apk" ]]; then
        copied_apk="release/wetyper-release.apk"
        cp "$release_apk" "$copied_apk"
        print_info "Release APK已复制到: $copied_apk"
    else
        copied_apk="release/wetyper-release-unsigned.apk"
        cp "$unsigned_apk" "$copied_apk"
        print_info "未签名APK已复制到: $copied_apk"
    fi

    apksigner_path="$(find "$HOME/Library/Android/sdk/build-tools" -name apksigner -type f 2>/dev/null | sort | tail -1)"
    if [[ -f "$release_apk" ]]; then
        if [[ -z "$apksigner_path" ]]; then
            print_warning "未找到 apksigner，跳过签名防篡改校验"
        else
            "$apksigner_path" verify --verbose "$copied_apk" >/dev/null
            print_success "签名校验通过；APK 被修改后将无法通过原签名校验"
        fi
    else
        print_warning "当前产物未签名，无法提供签名防篡改校验"
    fi
    
    echo
    print_info "注意：签名只能检测修改，不能阻止别人反编译后重新签名。mapping 文件请勿随 APK 分发。"
else
    print_error "构建失败，请检查错误信息"
    exit 1
fi
