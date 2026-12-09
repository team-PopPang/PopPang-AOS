package com.poppang.PopPang

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets.Type.navigationBars
import android.view.WindowInsets.Type.statusBars
import android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat.setDecorFitsSystemWindows
import com.google.android.gms.ads.MobileAds
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.firebase.messaging.FirebaseMessaging
import com.kakao.sdk.common.KakaoSdk
import com.poppang.PopPang.navigation.Navigation
import com.poppang.PopPang.ui.theme.PopPangAOSTheme
import com.poppang.PopPang.viewmodel.AddKeywordViewModel
import com.poppang.PopPang.viewmodel.CategoryItemViewModel
import com.poppang.PopPang.viewmodel.DuplicateNickname
import com.poppang.PopPang.viewmodel.PopupComingViewModel
import com.poppang.PopPang.viewmodel.PopupViewModel
import com.poppang.PopPang.viewmodel.RecommendPopupViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    companion object {
        private const val REQUEST_UPDATE = 100
        private const val PENDING_POPUP = "pending_shared_popup"
    }

    private val nicknameViewModel: DuplicateNickname by viewModels()
    private val keywordViewModel: AddKeywordViewModel by viewModels()
    private val categoryViewModel: CategoryItemViewModel by viewModels()
    private val popupcomingViewModel: PopupComingViewModel by viewModels()
    private val recommendPopupViewModel: RecommendPopupViewModel by viewModels()

    private val popupViewModel: PopupViewModel by viewModels()
    private var deepLinkPopupUuid by mutableStateOf<String?>(null)
    private fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.poppang.PopPang.datastore.AuthTokenStore.initialize(applicationContext)
        com.poppang.PopPang.datastore.FcmTokenStore.initialize(applicationContext)
        KakaoSdk.init(this, BuildConfig.KAKAO_KEY)
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(this@MainActivity) {}
        }
        val appUpdateManager = AppUpdateManagerFactory.create(this)
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        deepLinkPopupUuid = if (savedInstanceState?.containsKey(PENDING_POPUP) == true) {
            savedInstanceState.getString(PENDING_POPUP)
        } else {
            intent.sharedPopupUuid()
        }
        val listener = object : com.google.android.play.core.install.InstallStateUpdatedListener {
            override fun onStateUpdate(state: com.google.android.play.core.install.InstallState) {
                if (state.installStatus() == com.google.android.play.core.install.model.InstallStatus.DOWNLOADED) {
                    appUpdateManager.completeUpdate()
                    appUpdateManager.unregisterListener(this)
                }
            }
        }

        if (!isNetworkAvailable(this)) {
            AlertDialog.Builder(this)
                .setTitle("네트워크 오류")
                .setMessage("인터넷 연결이 필요합니다.\n앱을 종료합니다.")
                .setCancelable(false)
                .setPositiveButton("확인") { _, _ ->
                    finish()
                }
                .show()
            return
        }
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            val updateType = when {
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                else -> null
            }
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && updateType != null) {
                if (updateType == AppUpdateType.FLEXIBLE) {
                    appUpdateManager.registerListener(listener)
                }
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    updateType,
                    this,
                    REQUEST_UPDATE
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                val requestPermissionLauncher = registerForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { isGranted: Boolean ->
                }
                requestPermissionLauncher.launch(permission)
            }
        }
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                com.poppang.PopPang.datastore.FcmTokenStore.update(applicationContext, token)
            }
        }
        enableEdgeToEdge()
        setContent {
            PopPangAOSTheme {
                var hideSystemBars by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(hideSystemBars) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val controller = window.insetsController
                        if (hideSystemBars) {
                            setDecorFitsSystemWindows(window, false)
                            controller?.hide(statusBars() or navigationBars())
                            controller?.systemBarsBehavior = BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        } else {
                            setDecorFitsSystemWindows(window, true)
                            controller?.show(statusBars() or navigationBars())
                        }
                    } else {
                        setDecorFitsSystemWindows(window, !hideSystemBars)
                    }
                }
                Navigation(
                    nicknameViewModel = nicknameViewModel,
                    keywordViewModel = keywordViewModel,
                    categoryViewModel = categoryViewModel,
                    popupcomingViewModel = popupcomingViewModel,
                    popupViewModel = popupViewModel,
                    recommendPopupViewModel = recommendPopupViewModel,
                    hideSystemBars = { hide -> hideSystemBars = hide },
                    deepLinkPopupUuid = deepLinkPopupUuid,
                    onDeepLinkHandled = { handled ->
                        if (deepLinkPopupUuid == handled) deepLinkPopupUuid = null
                    },
                )
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_UPDATE && resultCode != RESULT_OK) {
            finish()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.sharedPopupUuid()?.let { deepLinkPopupUuid = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PENDING_POPUP, deepLinkPopupUuid)
    }

    override fun onResume() {
        super.onResume()
        if (!isNetworkAvailable(this)) {
            AlertDialog.Builder(this)
                .setTitle("네트워크 오류")
                .setMessage("인터넷 연결이 필요합니다.\n앱을 종료합니다.")
                .setCancelable(false)
                .setPositiveButton("확인") { _, _ ->
                    finish()
                }
                .show()
        }
    }
}

internal fun Intent.sharedPopupUuid(): String? {
    val uri = data ?: return null
    if (action != Intent.ACTION_VIEW || !uri.isHierarchical) return null
    val isShareLink = (uri.scheme == "kakao${BuildConfig.KAKAO_KEY}" && uri.host == "kakaolink") ||
        (uri.scheme == "https" && uri.host == "poppang.co.kr" && uri.path?.trimEnd('/') == "/store/detail")
    if (!isShareLink) return null
    return uri.getQueryParameter("popupUuid")?.trim()?.takeIf { it.isNotEmpty() }
        ?: uri.getQueryParameter("popupId")?.trim()?.takeIf { it.isNotEmpty() }
}
