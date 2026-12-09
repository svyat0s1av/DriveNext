package com.example.rentcar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import com.example.rentcar.data.Car
import com.google.android.material.button.MaterialButton
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class RentalActivity : BaseRentalActivity() {
    private var car: Car? = null
    private val zone = ZoneId.systemDefault()
    private val formatter = DateTimeFormatter.ofPattern("HH:mm, dd.MM.yyyy", Locale("ru", "RU"))
    private var start = LocalDate.now().plusDays(1).atTime(8, 0).atZone(zone).toInstant()
    private var end = start.plusSeconds(86400)
    private lateinit var submit: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setup(R.layout.activity_rental, "Оформление аренды")
        savedInstanceState?.let {
            start = Instant.ofEpochMilli(it.getLong("start", start.toEpochMilli()))
            end = Instant.ofEpochMilli(it.getLong("end", end.toEpochMilli()))
        }
        submit = findViewById(R.id.btnRentalContinue)
        submit.isEnabled = false
        val (name, license) = model.driver()
        if (savedInstanceState == null) {
            findViewById<EditText>(R.id.etDriverName).setText(name)
            findViewById<EditText>(R.id.etDriverLicense).setText(license)
        }
        findViewById<MaterialButton>(R.id.btnStartDate).setOnClickListener { pick(start) { start = it; render() } }
        findViewById<MaterialButton>(R.id.btnEndDate).setOnClickListener { pick(end) { end = it; render() } }
        findViewById<MaterialButton>(R.id.btnRentalRetry).setOnClickListener { load() }
        submit.setOnClickListener { book() }
        load()
    }

    private fun load() {
        runRequest("Не удалось загрузить данные. Попробуйте снова.", { model.car(intent.getLongExtra("car_id", -1)) }) { item ->
            car = item
            text(R.id.tvRentalCar, "${item.brand} ${item.model}")
            text(R.id.tvRentalPrice, "${item.pricePerDay} ₽ / день")
            text(R.id.tvRentalAddress, item.address ?: "Адрес не указан")
            image(R.id.ivRentalCar, item.imageUrl)
            findViewById<View>(R.id.rentalContent).visibility = View.VISIBLE
            findViewById<View>(R.id.btnRentalRetry).visibility = View.GONE
            render()
        }
    }

    private fun pick(value: Instant, selected: (Instant) -> Unit) {
        val local = value.atZone(zone)
        val dialog = DatePickerDialog(this, { _, y, m, d ->
            TimePickerDialog(this, { _, h, min ->
                selected(LocalDateTime.of(y, m + 1, d, h, min).atZone(zone).toInstant())
            }, local.hour, local.minute, true).show()
        }, local.year, local.monthValue - 1, local.dayOfMonth)
        dialog.datePicker.minDate = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        dialog.show()
    }

    private fun render() {
        text(R.id.btnStartDate, formatter.format(start.atZone(zone)))
        text(R.id.btnEndDate, formatter.format(end.atZone(zone)))
        val item = car ?: return
        val cost = model.cost(item, start, end)
        text(R.id.tvRentalCost, cost?.let { "Аренда (${it.days} сут.): ${it.rent} ₽" } ?: "Укажите корректные даты аренды")
        text(R.id.tvInsuranceCost, cost?.let { "Страховка: ${it.insurance} ₽" }.orEmpty())
        text(R.id.tvTotalCost, cost?.let { "Итого: ${it.total} ₽" }.orEmpty())
        text(R.id.tvDeposit, "Возвращаемый депозит: ${item.deposit} ₽")
        submit.isEnabled = cost != null && start.isAfter(Instant.now()) && !item.address.isNullOrBlank()
    }

    private fun book() {
        val item = car ?: return
        val name = findViewById<EditText>(R.id.etDriverName).text.toString().trim()
        val license = findViewById<EditText>(R.id.etDriverLicense).text.toString().trim()
        if (name.isBlank() || license.length != 10) {
            AlertDialog.Builder(this).setMessage("Укажите ФИО и номер водительского удостоверения из 10 символов.")
                .setPositiveButton("OK", null).show()
            return
        }
        if (!start.isAfter(Instant.now()) || model.cost(item, start, end) == null) {
            render()
            return
        }
        runRequest("Не удалось создать бронирование. Проверьте даты, доступность автомобиля и подключение к интернету.", {
            model.create(item, start, end, name, license)
        }) {
            val prefs = getSharedPreferences("app_preferences", MODE_PRIVATE)
            val email = prefs.getString("session_email", "").orEmpty()
            prefs.edit().putBoolean("search_results_open_$email", false).apply()
            startActivity(Intent(this, BookingSuccessActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("start", start.toEpochMilli())
        outState.putLong("end", end.toEpochMilli())
        super.onSaveInstanceState(outState)
    }
}
