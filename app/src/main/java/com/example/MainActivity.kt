package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.AppDatabase
import com.example.data.remote.TrainerFirestoreRepository
import com.example.data.repository.WorkoutRepository
import com.example.ui.navigation.EPTrainingApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.signOutWithCredentialClear
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.WorkoutViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.example.util.NotificationHelper.createNotificationChannels(this)
        setContent {
            MyApplicationTheme(darkTheme = true) {
                val auth = remember { FirebaseAuth.getInstance() }
                var currentUser by remember { mutableStateOf(auth.currentUser) }

                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth.addAuthStateListener(listener)
                    onDispose {
                        auth.removeAuthStateListener(listener)
                    }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onSignedIn = { signedInUser ->
                            currentUser = signedInUser
                        }
                    )
                } else {
                    key(user.uid) {
                        val appDb = remember { AppDatabase.getInstance(applicationContext) }
                        val workoutRepository = remember(appDb) { WorkoutRepository(appDb.workoutDao()) }
                        val trainerRepository = remember(user.uid) { TrainerFirestoreRepository(applicationContext) }
                        val vm: WorkoutViewModel = viewModel(
                            key = user.uid,
                            factory = object : ViewModelProvider.Factory {
                                @Suppress("UNCHECKED_CAST")
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    return WorkoutViewModel(
                                        repository = workoutRepository,
                                        trainerRepository = trainerRepository,
                                        currentUserId = user.uid,
                                        currentUserEmail = user.email.orEmpty(),
                                        currentUserDisplayName = user.displayName.orEmpty()
                                    ).apply {
                                        setApplicationContext(applicationContext)
                                    } as T
                                }
                            }
                        )
                        val scope = rememberCoroutineScope()
                        EPTrainingApp(
                            viewModel = vm,
                            onSignOut = {
                                vm.cancelRestTimerAndClearNotifications()
                                scope.launch {
                                    signOutWithCredentialClear(this@MainActivity)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

