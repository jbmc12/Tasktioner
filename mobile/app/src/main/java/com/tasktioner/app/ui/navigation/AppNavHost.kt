package com.tasktioner.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.tasktioner.app.data.Session
import com.tasktioner.app.data.SessionStore
import com.tasktioner.app.ui.account.AccountScreen
import com.tasktioner.app.ui.account.PreferencesScreen
import com.tasktioner.app.ui.auth.LoginScreen
import com.tasktioner.app.ui.auth.RegisterScreen
import com.tasktioner.app.ui.categories.CategoriesScreen
import com.tasktioner.app.ui.help.HelpScreen
import com.tasktioner.app.ui.overview.OverviewScreen
import com.tasktioner.app.ui.splash.SplashScreen
import com.tasktioner.app.ui.taskform.TaskFormScreen
import com.tasktioner.app.ui.tasks.TasksScreen

/**
 * Navigation map
 *   Splash → Login ⇄ Register        (guests)
 *   Splash → Tasks → TaskForm        (signed in; Tasks is the home screen)
 *            Tasks → Overview
 *            Tasks → Account → Overview / Preferences / Categories / Help
 *
 * @param session the current session (null when signed out), used for the avatar and profile
 * @param sessionStore to check the token, sign out, and listen for expired sessions
 * @param navController the back stack; created here unless a test passes its own
 */
@Composable
fun AppNavHost(session: Session?, sessionStore: SessionStore, navController: NavHostController = rememberNavController()) {

    // The server rejected the token (expired): back to sign in, with an explanation.
    LaunchedEffect(sessionStore) {
        sessionStore.expiredEvents.collect {
            navController.navigate(Login(sessionExpired = true)) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    // After signing in, Back must not return to the sign-in screen, so the whole back stack is cleared
    fun goHomeClearingBackStack() = navController.navigate(Tasks) {
        popUpTo(navController.graph.id) { inclusive = true }
    }

    NavHost(navController = navController, startDestination = Splash) {
        composable<Splash> {
            SplashScreen(
                onFinished = {
                    if (sessionStore.token != null) {
                        goHomeClearingBackStack()
                    } else {
                        navController.navigate(Login()) { popUpTo<Splash> { inclusive = true } }
                    }
                },
            )
        }
        composable<Login> { entry ->
            LoginScreen(
                sessionExpired = entry.toRoute<Login>().sessionExpired,
                accountDeleted = entry.toRoute<Login>().accountDeleted,
                onSignedIn = ::goHomeClearingBackStack,
                onCreateAccount = { navController.navigate(Register) },
                onHelp = { navController.navigate(Help) },
            )
        }
        composable<Register> {
            RegisterScreen(
                onRegistered = ::goHomeClearingBackStack,
                onBack = { navController.popBackStack() },
            )
        }
        composable<Tasks> {
            TasksScreen(
                avatar = session?.profile?.avatar,
                onNewTask = { navController.navigate(TaskForm()) },
                onEditTask = { id -> navController.navigate(TaskForm(taskId = id)) },
                onAccount = { navController.navigate(Account) },
                onOverview = { navController.navigate(Overview) },
            )
        }
        composable<TaskForm> { entry ->
            TaskFormScreen(
                taskId = entry.toRoute<TaskForm>().taskId,
                onClose = { navController.popBackStack() },
                onManageCategories = { navController.navigate(Categories) },
            )
        }
        composable<Categories> {
            CategoriesScreen(onBack = { navController.popBackStack() })
        }
        composable<Account> {
            AccountScreen(
                profile = session?.profile,
                onBack = { navController.popBackStack() },
                onOverview = { navController.navigate(Overview) },
                onPreferences = { navController.navigate(Preferences) },
                onCategories = { navController.navigate(Categories) },
                onHelp = { navController.navigate(Help) },
                onSignOut = {
                    sessionStore.clear()
                    navController.navigate(Login()) { popUpTo(navController.graph.id) { inclusive = true } }
                },
                onAccountDeleted = {
                    // Nothing signed-in may stay on the back stack: the account no longer exists
                    navController.navigate(Login(accountDeleted = true)) { popUpTo(navController.graph.id) { inclusive = true } }
                },
            )
        }
        composable<Overview> {
            OverviewScreen(
                onBack = { navController.popBackStack() },
                onNewTask = { navController.navigate(TaskForm()) },
            )
        }
        composable<Preferences> {
            PreferencesScreen(onBack = { navController.popBackStack() })
        }
        composable<Help> {
            HelpScreen(onBack = { navController.popBackStack() })
        }
    }
}
