package com.example.rentcar

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import coil.load
import com.example.rentcar.domain.car.CarForm
import com.example.rentcar.domain.car.CarForm.Companion.MAX_CAR_PHOTOS
import com.example.rentcar.presentation.car.AddCarViewModel
import com.example.rentcar.presentation.car.AddCarViewModel.AddCarStep
import java.io.File

class AddCarActivity : AppCompatActivity() {
    private val addCarViewModel: AddCarViewModel by viewModels()
    private lateinit var formInputs: List<EditText>
    private lateinit var transmissionSpinner: Spinner
    private lateinit var actionButton: Button
    private lateinit var photoViews: List<ImageView>
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_CAR_PHOTOS)
    ) { addCarViewModel.importSelectedPhotos(it) }
    private val documentPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { addCarViewModel.importSelectedPhotos(it) }
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { addCarViewModel.handleCameraResult(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_add_car)
        val rootView = findViewById<View>(R.id.addCarRoot)
        WindowCompat.getInsetsController(window, rootView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { contentView, insets ->
            val padding = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime() or
                    WindowInsetsCompat.Type.displayCutout()
            )
            contentView.setPadding(padding.left, padding.top, padding.right, padding.bottom)
            insets
        }
        if (intent.getBooleanExtra("published", false)) addCarViewModel.currentStep.value = AddCarStep.SUCCESS
        actionButton = findViewById(R.id.addCarActionButton)
        formInputs = listOf(
            R.id.carAddressInput, R.id.carYearInput, R.id.carBrandInput,
            R.id.carModelInput, R.id.carMileageInput, R.id.carDescriptionInput
        ).map { findViewById<EditText>(it) }
        transmissionSpinner = findViewById(R.id.transmissionSpinner)
        transmissionSpinner.adapter = ArrayAdapter.createFromResource(
            this, R.array.car_transmission_options, R.layout.car_spinner_item
        ).apply { setDropDownViewResource(R.layout.car_spinner_item) }
        transmissionSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                (view as? TextView)?.setTextColor(getColor(
                    if (position == 0) R.color.add_car_hint else R.color.add_car_text_primary
                ))
                updateActionButton()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = updateActionButton()
        }
        formInputs.forEach { it.doAfterTextChanged { updateActionButton() } }
        photoViews = listOf(
            R.id.coverPhotoView, R.id.secondPhotoView, R.id.thirdPhotoView, R.id.fourthPhotoView, R.id.fifthPhotoView
        ).map { findViewById<ImageView>(it) }
        photoViews.forEachIndexed { index, photoView ->
            photoView.setOnClickListener {
                if (index < addCarViewModel.photoPaths.value.orEmpty().size) {
                    AlertDialog.Builder(this).setMessage("Удалить фотографию?")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Удалить") { _, _ -> addCarViewModel.removePhoto(index) }.show()
                } else showPhotoSourceDialog()
            }
        }
        actionButton.setOnClickListener {
            if (addCarViewModel.currentStep.value == AddCarStep.SUCCESS) openHome() else addCarViewModel.advanceToNextStep(readCarForm())
        }
        findViewById<View>(R.id.addCarBackButton).setOnClickListener { goBack() }
        onBackPressedDispatcher.addCallback(this) { goBack() }
        findViewById<View>(R.id.retryButton).setOnClickListener { addCarViewModel.retryRequest() }
        addCarViewModel.currentStep.observe(this) { showStep(it) }
        addCarViewModel.photoPaths.observe(this) { selectedPaths ->
            photoViews.forEachIndexed { index, photoView ->
                val photoPath = selectedPaths.getOrNull(index)
                photoView.contentDescription = if (photoPath == null) "Добавить фотографию"
                    else "Фотография ${index + 1}. Нажмите, чтобы удалить"
                photoView.scaleType = if (photoPath == null) ImageView.ScaleType.CENTER
                    else ImageView.ScaleType.CENTER_CROP
                photoView.load(photoPath?.let { File(it) }) {
                    fallback(R.drawable.ic_add_car_photo)
                    error(R.drawable.ic_add_car_photo)
                }
            }
            updateActionButton()
        }
        addCarViewModel.isLoading.observe(this) { isLoading ->
            findViewById<View>(R.id.addCarLoadingOverlay).isVisible = isLoading
            formInputs.forEach { it.isEnabled = !isLoading }
            photoViews.forEach { it.isEnabled = !isLoading }
            transmissionSpinner.isEnabled = !isLoading
            updateActionButton()
        }
        addCarViewModel.isOffline.observe(this) { isOffline ->
            findViewById<View>(R.id.noConnectionRoot).isVisible = isOffline
            findViewById<View>(R.id.addCarContent).isVisible = !isOffline
        }
        addCarViewModel.errorMessage.observe(this) { message ->
            if (message != null) {
                AlertDialog.Builder(this).setMessage(message).setPositiveButton("ОК", null).show()
                addCarViewModel.errorMessage.value = null
            }
        }
        addCarViewModel.shouldOfferAnotherPhoto.observe(this) { shouldOffer ->
            if (shouldOffer) {
                addCarViewModel.shouldOfferAnotherPhoto.value = false
                AlertDialog.Builder(this).setMessage("Сделать ещё один снимок?")
                    .setNegativeButton("Готово", null)
                    .setPositiveButton("Снять ещё") { _, _ -> takePhoto() }.show()
            }
        }
    }

    private fun readCarForm(): CarForm {
        fun readInput(viewId: Int) = findViewById<EditText>(viewId).text.toString().trim()
        val selectedTransmission = if (transmissionSpinner.selectedItemPosition > 0) {
            transmissionSpinner.selectedItem.toString()
        } else ""
        return CarForm(
            address = readInput(R.id.carAddressInput),
            year = readInput(R.id.carYearInput),
            brand = readInput(R.id.carBrandInput),
            model = readInput(R.id.carModelInput),
            transmission = selectedTransmission,
            mileage = readInput(R.id.carMileageInput),
            description = readInput(R.id.carDescriptionInput)
        )
    }

    private fun updateActionButton() {
        actionButton.isEnabled = addCarViewModel.canAdvance(readCarForm())
    }

    private fun showStep(currentStep: AddCarStep) {
        if (currentStep == AddCarStep.SUCCESS && !intent.getBooleanExtra("published", false)) {
            startWithClearedBackStack(Intent(this, AddCarActivity::class.java).putExtra("published", true))
            return
        }
        currentFocus?.clearFocus()
        val scrollView = findViewById<ScrollView>(R.id.addCarScrollView)
        WindowCompat.getInsetsController(window, scrollView).hide(WindowInsetsCompat.Type.ime())
        scrollView.scrollTo(0, 0)
        findViewById<View>(R.id.addCarHeader).isVisible = currentStep != AddCarStep.SUCCESS
        findViewById<TextView>(R.id.addCarTitle).text = when (currentStep) {
            AddCarStep.INTRO -> "Стать арендодателем"
            AddCarStep.PHOTOS -> "Добавление фотографий"
            else -> "Добавление автомобиля"
        }
        findViewById<View>(R.id.ownerIntroSection).isVisible = currentStep == AddCarStep.INTRO
        findViewById<View>(R.id.carAddressSection).isVisible = currentStep == AddCarStep.ADDRESS
        findViewById<View>(R.id.carDetailsSection).isVisible = currentStep == AddCarStep.DETAILS
        findViewById<View>(R.id.carPhotosSection).isVisible = currentStep == AddCarStep.PHOTOS
        findViewById<View>(R.id.carAddedSection).isVisible = currentStep == AddCarStep.SUCCESS
        actionButton.text = when (currentStep) {
            AddCarStep.INTRO -> "Начать"
            AddCarStep.DETAILS -> "Отправить"
            AddCarStep.SUCCESS -> "На главную"
            else -> "Далее"
        }
        updateActionButton()
    }

    private fun showPhotoSourceDialog() {
        AlertDialog.Builder(this).setItems(arrayOf("Галерея", "Файлы", "Камера")) { _, sourceIndex ->
            try {
                when (sourceIndex) {
                    0 -> galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    1 -> documentPickerLauncher.launch(arrayOf("image/*"))
                    2 -> takePhoto()
                }
            } catch (e: Exception) {
                addCarViewModel.errorMessage.value = "Не удалось открыть выбор фотографий."
            }
        }.show()
    }

    private fun takePhoto() {
        try {
            cameraLauncher.launch(addCarViewModel.createCameraOutputUri())
        } catch (e: Exception) {
            addCarViewModel.handleCameraResult(false)
            addCarViewModel.errorMessage.value = "Не удалось запустить камеру."
        }
    }

    private fun goBack() {
        when {
            addCarViewModel.isLoading.value == true -> return
            addCarViewModel.isOffline.value == true -> addCarViewModel.returnToPreviousStep()
            addCarViewModel.currentStep.value == AddCarStep.SUCCESS -> openHome()
            addCarViewModel.currentStep.value == AddCarStep.INTRO -> startWithClearedBackStack(Intent(this, SettingsActivity::class.java))
            else -> addCarViewModel.returnToPreviousStep()
        }
    }

    private fun openHome() {
        val preferences = getSharedPreferences("app_preferences", MODE_PRIVATE)
        val sessionEmail = preferences.getString("session_email", "").orEmpty()
        preferences.edit().putBoolean("search_results_open_$sessionEmail", false).apply()
        startWithClearedBackStack(Intent(this, HomeActivity::class.java))
    }

    private fun startWithClearedBackStack(destinationIntent: Intent) {
        startActivity(destinationIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
