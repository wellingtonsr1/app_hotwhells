package br.com.diecastcollector.feature.transfer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Permissão de notificações pedida no momento da ação (A-04).
 *
 * Em Android 13+ (API 33+) a notificação de andamento do backup, restauração e importação
 * só aparece com `POST_NOTIFICATIONS`. A permissão é pedida quando o usuário inicia uma
 * transferência ou ativa o backup automático, nunca na abertura do app. Se o usuário
 * recusar, a ação continua: o trabalho roda em primeiro plano e o resultado aparece na tela,
 * só a notificação fica oculta.
 */
@Composable
internal fun rememberNotificationPermissionAction(): (onReady: () -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        val action = pending
        pending = null
        // Concedida ou recusada: a transferência não depende da notificação.
        action?.invoke()
    }
    return { action ->
        if (notificationsNeedPermission(context)) {
            pending = action
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }
}

/** `true` só em API 33+ enquanto a permissão de notificações não foi concedida. */
internal fun notificationsNeedPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
