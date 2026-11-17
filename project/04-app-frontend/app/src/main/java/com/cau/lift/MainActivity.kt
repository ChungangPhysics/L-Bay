package com.cau.lift

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.cau.lift.ui.theme.CAULiftTheme
import com.cau.lift.ui.CauLiftApp
import com.cau.lift.viewmodel.ElevatorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val elevatorViewModel = ViewModelProvider(this)[ElevatorViewModel::class.java]
        setContent {
            CAULiftTheme {
                CauLiftApp(viewModel = elevatorViewModel)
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
