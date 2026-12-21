package com.sennagiapp.mgaide.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sennagiapp.mgaide.data.model.MarketResourceItem
import com.sennagiapp.mgaide.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MarketViewModel : ViewModel() {
    private val _marketItems = MutableStateFlow<List<MarketResourceItem>>(emptyList())
    val marketItems: StateFlow<List<MarketResourceItem>> = _marketItems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        fetchMarketResources()
    }

    fun fetchMarketResources() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val items = RetrofitClient.apiService.getMarketResources()
                _marketItems.value = items
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }
}
