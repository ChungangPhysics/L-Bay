package com.cau.lift

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel
import android.content.pm.ApplicationInfo
import com.cau.lift.data.repository.HttpElevatorRepository
import com.cau.lift.data.repository.MockElevatorRepository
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
                return AccountViewModel(AccountRepository(EncryptedTokenStore(applicationContext))) as T
            }
        })[AccountViewModel::class.java]
    }
    private val elevatorViewModel: ElevatorViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
                    HttpElevatorRepository() else MockElevatorRepository()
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
                AccountEntry(accountViewModel, elevatorViewModel, favoritesViewModel, timetableViewModel)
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
