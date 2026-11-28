package space.replicant.holodeck

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import space.replicant.holodeck.ui.MainScreen
import space.replicant.holodeck.ui.theme.ReplicantHoloDeckTheme
import space.replicant.holodeck.viewmodel.HoloViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ReplicantHoloDeckTheme {
                val vm: HoloViewModel = viewModel()
                MainScreen(vm = vm)
            }
        }
    }
}
