package com.example.rentcar.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.rentcar.data.NetworkRepository

class MainViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = NetworkRepository(application)

    fun hasInternet(): Boolean {
        return repository.hasInternet()
    }
}
