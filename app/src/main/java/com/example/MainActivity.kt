package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.firebase.FormRepository
import com.example.ui.screens.FormWorkspaceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.FormaTheme
import com.example.ui.viewmodel.FormDetailViewModel
import com.example.ui.viewmodel.FormsHomeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_HOME = "forms_home"
private const val ROUTE_WORKSPACE = "form_workspace/{formId}/{initialTab}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FormaTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedFormaApp(
                currentUserId = uid,
                userDisplayName = user.displayName,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedFormaApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME
    ) {
        composable(route = ROUTE_HOME) {
            val homeViewModel: FormsHomeViewModel = viewModel(
                key = "home_$currentUserId",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FormsHomeViewModel(FormRepository(db), currentUserId)
                    }
                }
            )

            HomeScreen(
                viewModel = homeViewModel,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                onOpenForm = { formId, initialTab ->
                    navController.navigate("form_workspace/$formId/$initialTab")
                },
                onSignOut = {
                    signOut(credentialManager, scope)
                }
            )
        }

        composable(
            route = ROUTE_WORKSPACE,
            arguments = listOf(
                navArgument("formId") { type = NavType.StringType },
                navArgument("initialTab") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val formId = backStackEntry.arguments?.getString("formId").orEmpty()
            val initialTab = backStackEntry.arguments?.getInt("initialTab") ?: 0

            val detailViewModel: FormDetailViewModel = viewModel(
                key = "detail_${currentUserId}_$formId",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FormDetailViewModel(FormRepository(db), currentUserId, formId)
                    }
                }
            )

            FormWorkspaceScreen(
                viewModel = detailViewModel,
                initialTab = initialTab,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
