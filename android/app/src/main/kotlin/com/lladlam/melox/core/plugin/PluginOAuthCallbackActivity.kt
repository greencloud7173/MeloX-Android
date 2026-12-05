package com.lladlam.melox.core.plugin

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Only the state-bound code is accepted; intent extras and callback error descriptions are ignored. */
class PluginOAuthCallbackActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val callback = intent?.dataString
        if (callback == null) { finish(); return }
        scope.launch {
            val success = try { withContext(Dispatchers.IO) { PluginOAuth.complete(applicationContext, callback) }; true }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { false }
            Toast.makeText(this@PluginOAuthCallbackActivity, if (success) "插件登录成功" else "登录未完成，请返回插件设置重试", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
