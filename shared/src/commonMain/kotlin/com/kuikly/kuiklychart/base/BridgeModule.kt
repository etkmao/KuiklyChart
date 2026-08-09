package com.kuikly.kuiklychart.base

import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * Native 方法调用的结果回调。
 * success=true 表示成功，error 非空表示失败原因。
 */
internal typealias NativeCallback = (success: Boolean, error: String?) -> Unit

internal class BridgeModule : Module() {

    override fun moduleName(): String {
        return MODULE_NAME
    }

    fun closePage() {
        callNativeMethod(CLOSE_PAGE, null, null)
    }

    fun log(content: String) {
        val methodArgs = JSONObject()
        methodArgs.put("content", content)
        callNativeMethod(LOG, methodArgs, null)
    }

    fun toast(content: String) {
        val methodArgs = JSONObject()
        methodArgs.put("content", content)
        callNativeMethod(TOAST, methodArgs, null)
    }

    /**
     * 调用 Native 方法。
     * @param methodName 方法名
     * @param data 传递给 Native 的参数（可选）
     * @param onResult 结果回调（可选）
     */
    private fun callNativeMethod(
        methodName: String,
        data: JSONObject?,
        onResult: NativeCallback?,
    ) {
        try {
            toNative(
                false,
                methodName,
                data?.toString(),
                onResult?.let { callback ->
                    object : com.tencent.kuikly.core.module.CallbackFn {
                        override fun invoke(result: JSONObject?) {
                            callback(result != null, result?.toString())
                        }
                    }
                },
                false,
            )
        } catch (e: Exception) {
            onResult?.invoke(false, e.message ?: "Unknown error")
        }
    }

    companion object {
        const val MODULE_NAME = "HRBridgeModule"
        const val CLOSE_PAGE = "closePage"
        const val LOG = "log"
        const val TOAST = "toast"
    }
}
