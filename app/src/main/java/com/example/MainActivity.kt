package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.AppDatabase
import com.example.data.repository.WorkoutRepository
import com.example.ui.navigation.EPTrainingApp
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.WorkoutViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.example.util.NotificationHelper.createNotificationChannels(this)
        setContent {
            MyApplicationTheme(darkTheme = true) {
                val appDb = remember { AppDatabase.getInstance(applicationContext) }
                val workoutRepository = remember(appDb) { WorkoutRepository(appDb.workoutDao()) }
                val vm: WorkoutViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return WorkoutViewModel(
                                repository = workoutRepository
                            ).apply {
                                setApplicationContext(applicationContext)
                            } as T
                        }
                    }
                )
                EPTrainingApp(viewModel = vm)
            }
        }
    }
}

