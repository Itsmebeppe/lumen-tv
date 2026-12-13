package com.itsmebeppe.lumentv.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.itsmebeppe.lumentv.AppContainer
import com.itsmebeppe.lumentv.LumenApp

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as LumenApp).container

/** Crée un ViewModel lié à l'écran courant, avec accès aux dépendances de l'app. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = appContainer()
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}
