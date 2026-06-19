#!/bin/bash

# WeTyper 打包脚本
# 用于构建并签名Release版本APK

set -e  # 遇到错误立即退出

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 打印带颜色的消息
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
check_project_root() {
    if [[ ! -f "build.gradle" ]] || [[ ! -f "settings.gradle" ]]; then
        print_error "请在WeTyper项目根目录下运行此脚本"
        exit 1
    fi
}

# 清理之前的构建
clean_build() {
    print_info "清理之前的构建..."
    gradle clean
    print_success "构建清理完成"
}

# 构建Release APK
build_release() {
    print_info "构建Release版本..."
    gradle assembleRelease
    print_success "Release版本构建完成"
}

# 签名APK
sign_apk() {
    local unsigned_apk="app/build/outputs/apk/release/app-release-unsigned.apk"
    local signed_apk="release/wetyper-release-signed.apk"
    local keystore_file="release/wetyper-new.jks"
    
    if [[ ! -f "$unsigned_apk" ]]; then
        print_error "未找到未签名的APK文件: $unsigned_apk"
        exit 1
    fi
    
    if [[ ! -f "$keystore_file" ]]; then
        print_error "未找到签名文件: $keystore_file"
        exit 1
    fi
    
    print_info "签名APK..."
    
    # 提示用户输入密码
    read -sp "请输入keystore密码: " keystore_password
    echo
    
    # 使用apksigner签名
    local build_tools_dir=$(find ~/Library/Android/sdk/build-tools -name "apksigner" -type f | head -1)
    
    if [[ -z "$build_tools_dir" ]]; then
        print_error "未找到apksigner工具，请确保Android SDK已正确安装"
        exit 1
    fi
    
    "$build_tools_dir" sign \
        --ks "$keystore_file" \
        --ks-pass "pass:$keystore_password" \
        --out "$signed_apk" \
        "$unsigned_apk"
    
    print_success "APK签名完成: $signed_apk"
}

# 验证签名
verify_signature() {
    local signed_apk="release/wetyper-release-signed.apk"
    
    if [[ ! -f "$signed_apk" ]]; then
        print_warning "签名文件不存在，跳过验证"
        return
    fi
    
    print_info "验证签名..."
    
    local build_tools_dir=$(find ~/Library/Android/sdk/build-tools -name "apksigner" -type f | head -1)
    
    if [[ -n "$build_tools_dir" ]]; then
        "$build_tools_dir" verify "$signed_apk" && \
            print_success "签名验证通过" || \
            print_warning "签名验证失败"
    else
        print_warning "未找到apksigner工具，跳过签名验证"
    fi
}

# 显示APK信息
show_apk_info() {
    local signed_apk="release/wetyper-release-signed.apk"
    
    if [[ -f "$signed_apk" ]]; then
        print_info "APK信息:"
        ls -lh "$signed_apk"
        
        # 显示版本信息
        local version_info=$(aapt dump badging "$signed_apk" 2>/dev/null | grep "versionName")
        if [[ -n "$version_info" ]]; then
            print_info "版本信息: $version_info"
        fi
    fi
}

# 主函数
main() {
    echo -e "${BLUE}========================================${NC}"
    echo -e "${BLUE}       WeTyper 打包脚本${NC}"
    echo -e "${BLUE}========================================${NC}"
    echo
    
    check_project_root
    
    # 执行打包流程
    clean_build
    build_release
    sign_apk
    verify_signature
    show_apk_info
    
    echo
    print_success "打包完成！"
    echo -e "${GREEN}签名后的APK已保存到: release/wetyper-release-signed.apk${NC}"
}

# 运行主函数
main "$@"