package com.tanh.homecare_mobile.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import kotlin.reflect.KClass

internal class RoleViewModels {
    private val store = ViewModelStore()

    fun clear() = store.clear()

    inline fun <reified T : ViewModel> model(noinline factory: () -> T): T =
        model(T::class, factory)

    fun <T : ViewModel> model(type: KClass<T>, factory: () -> T): T {
        val provider = ViewModelProvider.create(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: KClass<VM>, extras: CreationExtras): VM =
                factory() as VM
        })
        return provider[type]
    }
}

internal fun NavGraphBuilder.roleDestination(
    navController: NavHostController,
    session: State<RoleViewModels?>,
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable RoleViewModels.(NavBackStackEntry) -> Unit
) {
    composable(route = route, arguments = arguments, deepLinks = deepLinks) { entry ->
        val models = session.value
        if (models != null) {
            key(models) { models.content(entry) }
        } else {
            LaunchedEffect(entry) {
                if (navController.currentBackStackEntry == entry) {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }
}
