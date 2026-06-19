#!/bin/bash

# WeTyper 快速打包脚本
# 无需交互，适合自动化构建

set -e

# 颜色定义
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m'

print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

# 检查是否在项目根目录
if [[ ! -f "build.gradle" ]] || [[ ! -f "settings.gradle" ]]; then
    echo "请在WeTyper项目根目录下运行此脚本"
    exit 1
fi

print_info "开始快速打包..."

# 清理并构建
gradle clean assembleRelease

# 检查构建结果
if [[ -f "app/build/outputs/apk/release/app-release-unsigned.apk" ]]; then
    print_success "构建完成！"
    
    # 复制到release目录
    cp "app/build/outputs/apk/release/app-release-unsigned.apk" "release/wetyper-release-unsigned.apk"
    print_info "未签名APK已复制到: release/wetyper-release-unsigned.apk"
    
    echo
    print_info "如需签名，请运行: ./build-release.sh"
else
    echo "构建失败，请检查错误信息"
    exit 1
fi