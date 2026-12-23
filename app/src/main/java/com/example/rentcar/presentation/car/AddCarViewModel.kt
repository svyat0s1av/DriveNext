package com.example.rentcar.presentation.car

import android.app.Application
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.rentcar.data.AddCarRepository
import com.example.rentcar.data.CarPhotoStore
import com.example.rentcar.data.NetworkRepository
import com.example.rentcar.domain.car.CarForm
import com.example.rentcar.domain.car.CarForm.Companion.MAX_CAR_PHOTOS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class AddCarViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {

    enum class AddCarStep { INTRO, ADDRESS, DETAILS, PHOTOS, SUCCESS }

    private val addCarRepository = AddCarRepository()
    private val networkRepository = NetworkRepository(application)
    private fun hasInternetConnection(): Boolean {
        val connectivityManager = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return false
        return networkRepository.hasInternet() && connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }

    private val photoStore = CarPhotoStore(application)
    private val draftId = savedState.get<String>("draft") ?: UUID.randomUUID().toString().also {
        savedState["draft"] = it
    }

    val currentStep = savedState.getLiveData("step", AddCarStep.INTRO)
    val photoPaths = savedState.getLiveData("photos", arrayListOf<String>())
    val isLoading = MutableLiveData(false)
    val isOffline = MutableLiveData(false)
    val errorMessage = MutableLiveData<String?>()
    val shouldOfferAnotherPhoto = MutableLiveData(false)
    private var pendingRequest: (suspend () -> Unit)? = null
    private var requestFailureMessage = ""

    fun canAdvance(carForm: CarForm): Boolean {
        if (isLoading.value == true) return false
        return when (currentStep.value) {
            AddCarStep.ADDRESS -> carForm.address.isNotBlank()
            AddCarStep.DETAILS -> carForm.isComplete()
            AddCarStep.PHOTOS -> photoPaths.value.orEmpty().size in 1..MAX_CAR_PHOTOS
            else -> true
        }
    }

    fun advanceToNextStep(carForm: CarForm) {
        if (!canAdvance(carForm)) return
        when (currentStep.value) {
            AddCarStep.INTRO -> currentStep.value = AddCarStep.ADDRESS
            AddCarStep.ADDRESS -> currentStep.value = AddCarStep.DETAILS
            AddCarStep.DETAILS -> {
                if (carForm.year.toIntOrNull() == null || carForm.mileage.toLongOrNull() == null) {
                    errorMessage.value = "Проверьте год выпуска и пробег."
                    return
                }
                runNetworkRequest("Не удалось отправить данные автомобиля.") {
                    addCarRepository.saveCarDraft(draftId, carForm)
                    currentStep.value = AddCarStep.PHOTOS
                }
            }
            AddCarStep.PHOTOS -> {
                val localPhotoPaths = photoPaths.value.orEmpty().toList()
                if (localPhotoPaths.any { !File(it).exists() }) {
                    photoPaths.value = ArrayList(localPhotoPaths.filter { File(it).exists() })
                    errorMessage.value = "Некоторые фотографии больше недоступны. Добавьте их повторно."
                    return
                }
                runNetworkRequest("Не удалось загрузить фотографии или добавить автомобиль.") {
                    addCarRepository.publishCar(draftId, localPhotoPaths)
                    currentStep.value = AddCarStep.SUCCESS
                    clearTemporaryPhotos()
                }
            }
            else -> Unit
        }
    }

    fun returnToPreviousStep() {
        if (isLoading.value == true) return
        if (isOffline.value == true) {
            pendingRequest = null
            isOffline.value = false
            return
        }
        currentStep.value = when (currentStep.value) {
            AddCarStep.ADDRESS -> AddCarStep.INTRO
            AddCarStep.DETAILS -> AddCarStep.ADDRESS
            AddCarStep.PHOTOS -> AddCarStep.DETAILS
            else -> return
        }
    }

    private fun runNetworkRequest(message: String, operation: suspend () -> Unit) {
        requestFailureMessage = message
        pendingRequest = operation
        if (!hasInternetConnection()) {
            isOffline.value = true
            return
        }
        isLoading.value = true
        isOffline.value = false
        viewModelScope.launch {
            try {
                operation()
                pendingRequest = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!hasInternetConnection() || e is java.net.UnknownHostException) {
                    isOffline.value = true
                } else {
                    pendingRequest = null
                    errorMessage.value = when {
                        e.message?.contains("JWT", true) == true ->
                            "Сеанс истёк. Войдите в аккаунт повторно."
                        e.message?.contains("PGRST202") == true ->
                            "Функции добавления автомобиля отсутствуют в Supabase. Выполните add_car_supabase.sql."
                        e.message?.contains("row-level security", true) == true ->
                            "Supabase отклонил загрузку. Проверьте права доступа к фотографиям."
                        e.message?.contains("Bucket not found", true) == true ->
                            "В Supabase не найдено хранилище drivenext-cars."
                        e.message?.contains("Photo missing", true) == true ->
                            "Загрузились не все фотографии. Повторите отправку."
                        else -> "$message Повторите попытку."
                    }
                }
            } finally {
                isLoading.value = false
            }
        }
    }

    fun retryRequest() {
        if (isLoading.value != true) pendingRequest?.let { runNetworkRequest(requestFailureMessage, it) }
    }

    fun createCameraOutputUri(): Uri {
        val cameraFile = photoStore.createCameraFile()
        savedState["camera"] = cameraFile.absolutePath
        return photoStore.getFileUri(cameraFile)
    }

    fun handleCameraResult(wasSaved: Boolean) {
        val cameraFile = savedState.remove<String>("camera")?.let { File(it) } ?: return
        if (!wasSaved || cameraFile.length() == 0L) {
            cameraFile.delete()
            return
        }
        importSelectedPhotos(listOf(photoStore.getFileUri(cameraFile)), cameraFile)
    }

    fun importSelectedPhotos(selectedUris: List<Uri>, cameraOutputFile: File? = null) {
        if (selectedUris.isEmpty() || isLoading.value == true) return
        val updatedPhotoPaths = ArrayList(photoPaths.value.orEmpty())
        val availableSlots = MAX_CAR_PHOTOS - updatedPhotoPaths.size
        isLoading.value = true
        viewModelScope.launch {
            var hasImportError = false
            try {
                for (uri in selectedUris.distinct().take(availableSlots)) {
                    try {
                        updatedPhotoPaths.add(photoStore.cachePhoto(uri))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        hasImportError = true
                    }
                }
                photoPaths.value = updatedPhotoPaths
                if (hasImportError) errorMessage.value = "Не удалось прочитать фотографию. Выберите другой файл."
                else if (selectedUris.size > availableSlots) errorMessage.value = "Можно добавить не более пяти фотографий."
                else if (cameraOutputFile != null && updatedPhotoPaths.size < MAX_CAR_PHOTOS) shouldOfferAnotherPhoto.value = true
            } finally {
                cameraOutputFile?.delete()
                isLoading.value = false
            }
        }
    }

    fun removePhoto(index: Int) {
        if (isLoading.value == true) return
        val localPhotoPaths = ArrayList(photoPaths.value.orEmpty())
        if (index in localPhotoPaths.indices) {
            File(localPhotoPaths.removeAt(index)).delete()
            photoPaths.value = localPhotoPaths
        }
    }

    private fun clearTemporaryPhotos() {
        photoPaths.value.orEmpty().forEach { File(it).delete() }
        savedState.get<String>("camera")?.let { File(it).delete() }
        photoPaths.value = arrayListOf()
    }

    override fun onCleared() {
        clearTemporaryPhotos()
        super.onCleared()
    }
}
