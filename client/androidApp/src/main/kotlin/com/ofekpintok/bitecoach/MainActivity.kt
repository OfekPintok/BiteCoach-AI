package com.ofekpintok.bitecoach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import com.ofekpintok.bitecoach.di.sharedCoreModules
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val koin = GlobalContext.getOrNull() ?: startKoin {
            modules(sharedCoreModules(listOf(createBackendFlavorModule(applicationContext))))
        }.koin

        val navigator = koin.get<AppNavigator>()

        setContent {
            App(navigator = navigator)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}