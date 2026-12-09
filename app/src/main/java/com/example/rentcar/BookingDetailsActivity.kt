package com.example.rentcar

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.example.rentcar.data.Booking
import com.google.android.material.button.MaterialButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class BookingDetailsActivity : BaseRentalActivity() {
    private var booking: Booking? = null
    private val formatter = DateTimeFormatter.ofPattern("HH:mm, dd.MM.yyyy").withZone(ZoneId.systemDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setup(R.layout.activity_booking_details, "Бронирование")
        findViewById<MaterialButton>(R.id.btnBookingDetailsRetry).setOnClickListener { load() }
        findViewById<MaterialButton>(R.id.btnCancelBooking).setOnClickListener {
            val item = booking ?: return@setOnClickListener
            AlertDialog.Builder(this).setMessage("Отменить бронирование?")
                .setNegativeButton("Нет", null).setPositiveButton("Да") { _, _ -> cancel(item.id) }.show()
        }
        load()
    }

    private fun load() {
        runRequest("Не удалось загрузить данные. Попробуйте снова.", { model.booking(intent.getLongExtra("booking_id", -1)) }) { item ->
            booking = item
            text(R.id.lab4Title, "Бронирование № ${item.id}")
            text(R.id.tvBookingCar, "${item.brand} ${item.model}")
            text(R.id.tvBookingPrice, "${item.pricePerDay} ₽ / день")
            image(R.id.ivBookingCar, item.imageUrl)
            text(R.id.tvBookingInfo, listOf(
                "Адрес: ${item.address}", "Начало аренды: ${formatter.format(Instant.parse(item.startAt))}",
                "Конец аренды: ${formatter.format(Instant.parse(item.endAt))}", "ФИО водителя: ${item.driverName}",
                "Номер ВУ: ${item.licenseNumber}", "Статус аренды: ${item.statusLabel()}"
            ).joinToString("\n\n"))
            text(R.id.tvBookingCosts, "Аренда: ${item.rentalCost} ₽\nСтраховка: ${item.insuranceCost} ₽\nОбщая сумма: ${item.totalCost} ₽")
            findViewById<View>(R.id.bookingDetailsContent).visibility = View.VISIBLE
            findViewById<View>(R.id.btnBookingDetailsRetry).visibility = View.GONE
            findViewById<View>(R.id.btnCancelBooking).visibility = if (item.isActive()) View.VISIBLE else View.GONE
        }
    }

    private fun cancel(id: Long) {
        runRequest("Не удалось отменить бронирование. Попробуйте снова.", { model.cancel(id) }) { finish() }
    }
}
