package com.nuru.app.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuru.app.nativebridge.NativeGateway
import com.nuru.app.nativebridge.NativeHealth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val nativeGateway: NativeGateway,
) : ViewModel() {
    private val _nativeHealth = MutableStateFlow<NativeHealth>(NativeHealth.Checking)
    val nativeHealth: StateFlow<NativeHealth> = _nativeHealth.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _nativeHealth.value = NativeHealth.Checking
        viewModelScope.launch {
            _nativeHealth.value = nativeGateway.healthCheck()
        }
    }
}
