package com.example.recordatorios.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.recordatorios.RecordatoriosApp
import com.example.recordatorios.data.AppContainer

/** Acceso al contenedor de dependencias desde las fábricas de ViewModel. */
fun CreationExtras.contenedor(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as RecordatoriosApp).contenedor
