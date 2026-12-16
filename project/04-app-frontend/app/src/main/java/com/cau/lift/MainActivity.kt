package com.cau.lift

import android.os.Bundle
import android.content.Intent
import com.cau.lift.data.repository.BackendConfig
import com.cau.lift.ui.ServerSettingsDialog
import com.cau.lift.viewmodel.ServerSettingsViewModel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel
import android.content.pm.ApplicationInfo
import com.cau.lift.data.repository.HttpElevatorRepository
import com.cau.lift.data.repository.MockElevatorRepository
import com.cau.lift.data.repository.FirstClassDepartureStore
import androidx.compose.material3.Text
import android.content.Context
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cau.lift.viewmodel.TimetableViewModel
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.cau.lift.ui.theme.CAULiftTheme
import com.cau.lift.viewmodel.ElevatorViewModel
import com.cau.lift.viewmodel.AccountViewModel
import com.cau.lift.viewmodel.FavoritesViewModel
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.EncryptedTokenStore
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.ui.account.AccountEntry
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class MainActivity : ComponentActivity() {
    private val serverSettings by lazy {
        if (packageName != "com.cau.lift.demo" && applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) null
        else ViewModelProvider(this, viewModelFactory {
            initializer {
                ServerSettingsViewModel(getSharedPreferences("demo_server", Context.MODE_PRIVATE))
            }
        })[ServerSettingsViewModel::class.java]
    }
    private val serverOrigin get() = serverSettings?.active ?: BackendConfig.BASE_URL

    private val timetableViewModel: TimetableViewModel by lazy {
        ViewModelProvider(this, viewModelFactory {
            initializer {
                TimetableViewModel(accountViewModel.repository, getSharedPreferences("guest_timetable", Context.MODE_PRIVATE))
            }
        })[TimetableViewModel::class.java]
    }
    private val favoritesViewModel: FavoritesViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return FavoritesViewModel(accountViewModel.repository) as T
            }
        })[FavoritesViewModel::class.java]
    }
    private val accountViewModel: AccountViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                val repository = AccountRepository(
                    EncryptedTokenStore(applicationContext, serverOrigin),
                    offlineDemo = serverSettings == null,
                )
                return AccountViewModel(repository) as T
            }
        })[AccountViewModel::class.java]
    }
    private val elevatorViewModel: ElevatorViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = if (serverSettings != null)
                    HttpElevatorRepository(origin = serverOrigin) else MockElevatorRepository()
                @Suppress("UNCHECKED_CAST")
                return ElevatorViewModel(repository) as T
            }
        })[ElevatorViewModel::class.java]
    }

    override fun onStop() {
        elevatorViewModel.setActive(false)
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirstClassDepartureStore.initialize(this)
        enableEdgeToEdge()
        lifecycleScope.launch {
            var previousSession: String? = null
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                accountViewModel.session.collect { session ->
                    if (session.sessionId != previousSession) {
                        elevatorViewModel.clearSession()
                        previousSession = session.sessionId
                    }
                    elevatorViewModel.setActive(session.phase != SessionPhase.CHECKING)
                }
            }
        }
        setContent {
            CAULiftTheme {
                AccountEntry(accountViewModel, elevatorViewModel, favoritesViewModel, timetableViewModel,
                    onServerSettings = serverSettings?.let { it::open })
                serverSettings?.let { settings ->
                    ServerSettingsDialog(settings) {
                        // 새 화면과 저장소를 함께 만들어 이전 응답과 세션을 분리한다.
                        startActivity(Intent(this@MainActivity, MainActivity::class.java))
                        finish()
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    CAULiftTheme {
        Greeting("Android")
    }
}

