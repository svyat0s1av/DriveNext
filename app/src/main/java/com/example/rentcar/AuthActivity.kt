package com.example.rentcar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.example.rentcar.data.AuthRepository
import com.example.rentcar.data.SupabaseConfig
import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences("app_preferences", MODE_PRIVATE) }
    private val worker = Executors.newSingleThreadExecutor()

    private var regEmail = ""
    private var regPassword = ""
    private var lastName = ""
    private var firstName = ""
    private var middleName = ""
    private var birthDate = ""
    private var gender = ""
    private var licenseNumber = ""
    private var licenseDate = ""

    private enum class PhotoTarget { PROFILE, LICENSE, PASSPORT }
    private var photoTarget = PhotoTarget.PROFILE
    private var pendingCameraUri: Uri? = null
    private var profileUri: Uri? = null
    private var licenseUri: Uri? = null
    private var passportUri: Uri? = null

    private val galleryPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            showPickedPhoto(uri)
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) pendingCameraUri?.let { showPickedPhoto(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!handleOAuthCallback(intent)) {
            if (intent.getBooleanExtra("show_login", false)) {
                showLoginScreen()
            } else {
                showChoiceScreen()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthCallback(intent)
    }


    private fun handleOAuthCallback(intent: Intent?): Boolean {
        val uri = intent?.data ?: return false

        if (uri.scheme != "com.example.rentcar" ||
            uri.host != "login-callback") {
            return false
        }

        showLoginScreen()

        lifecycleScope.launch {
            try {
                val code = uri.getQueryParameter("code")
                    ?: throw IllegalStateException(
                        "Не удалось получить код авторизации"
                    )

                SupabaseConfig.client.auth
                    .exchangeCodeForSession(code)

                val email = SupabaseConfig.client.auth
                    .currentUserOrNull()?.email

                getSharedPreferences(
                    "app_preferences",
                    MODE_PRIVATE
                ).edit()
                    .putString("session_email", email)
                    .apply()

                openHome()

            } catch (e: Exception) {
                Toast.makeText(
                    this@AuthActivity,
                    e.message ?: "Ошибка авторизации",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        return true
    }


    private fun showChoiceScreen() {
        setContentView(R.layout.activity_auth_choice)
        findViewById<MaterialButton>(R.id.btnGoLogin).setOnClickListener { showLoginScreen() }
        findViewById<MaterialButton>(R.id.btnGoRegister).setOnClickListener { showRegister1() }
    }

    private fun showLoginScreen() {
        setContentView(R.layout.activity_login)
        val email = findViewById<TextInputEditText>(R.id.etLoginEmail)
        val password = findViewById<TextInputEditText>(R.id.etLoginPassword)
        val button = findViewById<MaterialButton>(R.id.btnLogin)
        val error = findViewById<TextView>(R.id.tvLoginError)

        button.isEnabled = false
        val updateButton = {
            button.isEnabled = validEmail(email.text.toString()) &&
                !password.text.isNullOrBlank()
        }
        email.afterTextChanged { updateButton() }
        password.afterTextChanged { updateButton() }

        findViewById<TextView>(R.id.tvLoginBack).setOnClickListener { showChoiceScreen() }
        findViewById<TextView>(R.id.tvGoRegisterFromLogin).setOnClickListener { showRegister1() }

        button.setOnClickListener {
            val enteredEmail = email.text.toString().trim()
            val enteredPassword = password.text.toString()
            if (!validEmail(enteredEmail)) {
                error.showError("Введите корректный адрес электронной почты.")
                return@setOnClickListener
            }
            if (enteredPassword.isBlank()) {
                error.showError("Введите пароль.")
                return@setOnClickListener
            }

            if (SupabaseConfig.USE_DEMO_MODE) {
                prefs.edit().putBoolean("demo_session", true)
                    .putString("session_email", enteredEmail).apply()
                openHome()
            } else {
                button.isEnabled = false
                button.text = "Выполняется вход..."
                worker.execute {
                    try {
                        val result = AuthRepository.signIn(enteredEmail, enteredPassword)
                        val token = result.optString("access_token")
                        if (token.isBlank()) throw IllegalStateException("Сервер не вернул токен.")
                        runOnUiThread {
                            prefs.edit().putString("access_token", token)
                                .putString("session_email", enteredEmail).apply()
                            openHome()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            button.isEnabled = true
                            button.text = "Войти"
                            error.showError(e.message ?: "Не удалось выполнить вход.")
                        }
                    }
                }
            }
        }

        findViewById<MaterialButton>(R.id.btnGoogleLogin).setOnClickListener {
            startGoogleAuth()
        }
    }


    private fun startGoogleAuth() {
        lifecycleScope.launch {
            try {
                SupabaseConfig.client.auth.signInWith(Google)
            } catch (e: Exception) {
                Toast.makeText(
                    this@AuthActivity,
                    e.message ?: "Ошибка входа через Google",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }


    private fun showRegister1() {
        setContentView(R.layout.activity_register_step1)
        val email = findViewById<TextInputEditText>(R.id.etRegEmail)
        val password = findViewById<TextInputEditText>(R.id.etRegPassword)
        val confirm = findViewById<TextInputEditText>(R.id.etRegConfirmPassword)
        val terms = findViewById<CheckBox>(R.id.cbTerms)
        val error = findViewById<TextView>(R.id.tvRegister1Error)

        email.setText(regEmail)
        password.setText(regPassword)

        findViewById<TextView>(R.id.tvRegister1Back).setOnClickListener { showChoiceScreen() }
        findViewById<MaterialButton>(R.id.btnRegister1Next).setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            val c = confirm.text.toString()
            when {
                !validEmail(e) -> error.showError("Введите корректный адрес электронной почты.")
                p.isBlank() || c.isBlank() -> error.showError("Заполните оба поля пароля.")
                p != c -> error.showError("Пароли не совпадают.")
                !terms.isChecked -> error.showError(
                    "Необходимо согласиться с условиями обслуживания и политикой конфиденциальности."
                )
                else -> {
                    regEmail = e
                    regPassword = p
                    showRegister2()
                }
            }
        }
    }

    private fun showRegister2() {
        setContentView(R.layout.activity_register_step2)
        val last = findViewById<TextInputEditText>(R.id.etLastName)
        val first = findViewById<TextInputEditText>(R.id.etFirstName)
        val middle = findViewById<TextInputEditText>(R.id.etMiddleName)
        val date = findViewById<TextInputEditText>(R.id.etBirthDate)
        val group = findViewById<RadioGroup>(R.id.rgGender)
        val error = findViewById<TextView>(R.id.tvRegister2Error)

        last.setText(lastName)
        first.setText(firstName)
        middle.setText(middleName)
        date.setText(birthDate)
        when (gender) {
            "Мужской" -> group.check(R.id.rbMale)
            "Женский" -> group.check(R.id.rbFemale)
        }

        date.setOnClickListener {
            showDatePicker("Дата рождения", "MM/dd/yyyy") {
                birthDate = it
                date.setText(it)
            }
        }

        findViewById<TextView>(R.id.tvRegister2Back).setOnClickListener { showRegister1() }
        findViewById<MaterialButton>(R.id.btnRegister2Next).setOnClickListener {
            val selectedGender = when (group.checkedRadioButtonId) {
                R.id.rbMale -> "Мужской"
                R.id.rbFemale -> "Женский"
                else -> ""
            }
            when {
                last.text.isNullOrBlank() || first.text.isNullOrBlank() ||
                    date.text.isNullOrBlank() || selectedGender.isBlank() ->
                    error.showError("Пожалуйста, заполните все обязательные поля.")
                !validDate(date.text.toString(), "MM/dd/yyyy") ->
                    error.showError("Введите корректную дату рождения.")
                else -> {
                    lastName = last.text.toString().trim()
                    firstName = first.text.toString().trim()
                    middleName = middle.text.toString().trim()
                    birthDate = date.text.toString()
                    gender = selectedGender
                    showRegister3()
                }
            }
        }
    }

    private fun showRegister3() {
        setContentView(R.layout.activity_register_step3)
        val license = findViewById<TextInputEditText>(R.id.etLicenseNumber)
        val date = findViewById<TextInputEditText>(R.id.etLicenseIssueDate)
        val error = findViewById<TextView>(R.id.tvRegister3Error)
        license.setText(licenseNumber)
        date.setText(licenseDate)

        date.setOnClickListener {
            showDatePicker("Дата выдачи водительского удостоверения", "dd/MM/yyyy") {
                licenseDate = it
                date.setText(it)
            }
        }

        findViewById<MaterialButton>(R.id.btnChooseProfilePhoto).setOnClickListener {
            choosePhoto(PhotoTarget.PROFILE)
        }
        findViewById<MaterialButton>(R.id.btnChooseLicensePhoto).setOnClickListener {
            choosePhoto(PhotoTarget.LICENSE)
        }
        findViewById<MaterialButton>(R.id.btnChoosePassportPhoto).setOnClickListener {
            choosePhoto(PhotoTarget.PASSPORT)
        }

        profileUri?.let { findViewById<ImageView>(R.id.ivProfilePreview).setImageURI(it) }
        licenseUri?.let { findViewById<ImageView>(R.id.ivLicensePreview).setImageURI(it) }
        passportUri?.let { findViewById<ImageView>(R.id.ivPassportPreview).setImageURI(it) }

        findViewById<TextView>(R.id.tvRegister3Back).setOnClickListener {
            licenseNumber = license.text.toString()
            licenseDate = date.text.toString()
            showRegister2()
        }
        val nextButton = findViewById<MaterialButton>(R.id.btnRegister3Next)
        nextButton.setOnClickListener {
            licenseNumber = license.text.toString().trim()
            licenseDate = date.text.toString().trim()
            when {
                licenseNumber.length != 10 ->
                    error.showError("Номер водительского удостоверения должен содержать 10 символов.")
                !validDate(licenseDate, "dd/MM/yyyy") ->
                    error.showError("Введите корректную дату выдачи.")
                licenseUri == null || passportUri == null ->
                    error.showError("Пожалуйста, загрузите все необходимые фото.")
                else -> finishRegistration(nextButton, error)
            }
        }
    }

    private fun finishRegistration(button: MaterialButton, error: TextView) {
        button.isEnabled = false
        button.text = "Завершение регистрации..."

        if (SupabaseConfig.USE_DEMO_MODE) {
            prefs.edit()
                .putBoolean("demo_session", true)
                .putString("session_email", regEmail)
                .putString("registered_first_name", firstName)
                .putString("registered_last_name", lastName)
                .putString("profile_photo_uri", profileUri?.toString())
                .putString("license_photo_uri", licenseUri?.toString())
                .putString("passport_photo_uri", passportUri?.toString())
                .apply()
            showSuccess("Аккаунт создан в демонстрационном режиме.")
            return
        }

        val metadata = JSONObject()
            .put("last_name", lastName)
            .put("first_name", firstName)
            .put("middle_name", middleName)
            .put("birth_date", birthDate)
            .put("gender", gender)
            .put("license_number", licenseNumber)
            .put("license_issue_date", licenseDate)

        worker.execute {
            try {
                val result = AuthRepository.signUp(regEmail, regPassword, metadata)
                val token = result.optString("access_token")
                runOnUiThread {
                    val edit = prefs.edit()
                        .putString("session_email", regEmail)
                        .putString("registered_first_name", firstName)
                        .putString("registered_last_name", lastName)
                        .putString("registered_middle_name", middleName)
                        .putString("birth_date", birthDate)
                        .putString("gender", gender)
                        .putString("profile_photo_uri", profileUri?.toString())
                        .putString("license_photo_uri", licenseUri?.toString())
                        .putString("passport_photo_uri", passportUri?.toString())
                    if (token.isNotBlank()) edit.putString("access_token", token)
                    edit.apply()
                    showSuccess(
                        if (token.isBlank())
                            "Аккаунт создан. Проверьте почту, если подтверждение email включено."
                        else "Регистрация успешно завершена."
                    )
                }
            } catch (e: Exception) {
                runOnUiThread {
                    button.isEnabled = true
                    button.text = "Далее"
                    error.showError(e.message ?: "Не удалось завершить регистрацию.")
                }
            }
        }
    }

    private fun showSuccess(message: String) {
        setContentView(R.layout.activity_register_success)
        findViewById<TextView>(R.id.tvSuccessDescription).text = message
        findViewById<MaterialButton>(R.id.btnSuccessContinue).setOnClickListener { openHome() }
    }

    private fun showDatePicker(title: String, format: String, onSelected: (String) -> Unit) {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(title)
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            val formatter = SimpleDateFormat(format, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            onSelected(formatter.format(Date(millis)))
        }
        picker.show(supportFragmentManager, "date_picker")
    }

    private fun validDate(value: String, format: String): Boolean {
        return try {
            val f = SimpleDateFormat(format, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val d = f.parse(value)
            d != null && f.format(d) == value
        } catch (_: Exception) {
            false
        }
    }

    private fun validEmail(value: String): Boolean =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.(com|ru)$", RegexOption.IGNORE_CASE)
            .matches(value)

    private fun choosePhoto(target: PhotoTarget) {
        photoTarget = target
        AlertDialog.Builder(this)
            .setTitle("Добавить фотографию")
            .setItems(arrayOf("Выбрать из галереи", "Сделать фото")) { _, index ->
                if (index == 0) {
                    galleryPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else openCamera()
            }
            .show()
    }

    private fun openCamera() {
        try {
            val dir = File(cacheDir, "images").apply { mkdirs() }
            val file = File.createTempFile("rentcar_${System.currentTimeMillis()}_", ".jpg", dir)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть камеру: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showPickedPhoto(uri: Uri) {
        when (photoTarget) {
            PhotoTarget.PROFILE -> {
                profileUri = uri
                findViewById<ImageView>(R.id.ivProfilePreview).setImageURI(uri)
                findViewById<MaterialButton>(R.id.btnChooseProfilePhoto).text = "Фото выбрано"
            }
            PhotoTarget.LICENSE -> {
                licenseUri = uri
                findViewById<ImageView>(R.id.ivLicensePreview).setImageURI(uri)
                findViewById<MaterialButton>(R.id.btnChooseLicensePhoto).text = "Фото выбрано"
            }
            PhotoTarget.PASSPORT -> {
                passportUri = uri
                findViewById<ImageView>(R.id.ivPassportPreview).setImageURI(uri)
                findViewById<MaterialButton>(R.id.btnChoosePassportPhoto).text = "Фото выбрано"
            }
        }
    }

    private fun openHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }

    private fun TextView.showError(message: String) {
        text = message
        visibility = View.VISIBLE
    }

    private fun EditText.afterTextChanged(action: () -> Unit) {
        addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = action()
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
