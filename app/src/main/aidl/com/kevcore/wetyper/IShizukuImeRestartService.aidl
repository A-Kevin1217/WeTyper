package com.kevcore.wetyper;

interface IShizukuImeRestartService {
    String restartWeType(String currentImeId, String targetPackage);
    void destroy();
}
