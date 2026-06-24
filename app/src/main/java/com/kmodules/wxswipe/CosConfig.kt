package com.kevcore.wetyper

/**
 * 腾讯云 COS 配置
 * 用于存储激活码信息
 */
object CosConfig {
    // COS 访问密钥
    const val SECRET_ID = "***REMOVED***"
    const val SECRET_KEY = "***REMOVED***"
    
    // COS 存储桶信息
    const val BUCKET_NAME = "***REMOVED***"
    const val REGION = "ap-nanjing"
    const val ENDPOINT = "cos.ap-nanjing.myqcloud.com"
    
    // 激活码文件路径
    const val LICENSE_FILE_PATH = "wetyper/licenses.json"
    const val ACTIVATION_RECORD_PATH = "wetyper/activations.json"
}