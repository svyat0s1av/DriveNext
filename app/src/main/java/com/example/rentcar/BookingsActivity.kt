package com.example.rentcar

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.rentcar.data.Booking
import com.google.android.material.button.MaterialButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class BookingsActivity : BaseRentalActivity() {
    private val formatter = DateTimeFormatter.ofPattern("HH:mm, dd.MM.yyyy").withZone(ZoneId.systemDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setup(R.layout.activity_bookings, "Мои бронирования")
        findViewById<MaterialButton>(R.id.btnBookingsRetry).setOnClickListener { load() }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        runRequest("Не удалось загрузить данные. Попробуйте снова.", { model.bookings() }) { items ->
            val list = findViewById<LinearLayout>(R.id.bookingList)
            list.removeAllViews()
            val active = items.filter { it.isActive() }
            val ended = items.filterNot { it.isActive() }
            section(list, "Активные", active)
            section(list, "Завершённые", ended)
            findViewById<View>(R.id.btnBookingsRetry).visibility = View.GONE
        }
    }

    private fun section(list: LinearLayout, title: String, items: List<Booking>) {
        addText(list, title, true)
        if (items.isEmpty()) addText(list, "Нет бронирований", false)
        for (booking in items) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 12, 0, 12)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    startActivity(Intent(this@BookingsActivity, BookingDetailsActivity::class.java).putExtra("booking_id", booking.id))
                }
            }
            addText(row, "${booking.brand} ${booking.model}", true)
            val info = if (booking.isActive()) "Начало аренды: ${formatter.format(Instant.parse(booking.startAt))}"
            else if (booking.status == "cancelled") "Отменено" else "Аренда завершена: ${formatter.format(Instant.parse(booking.endAt))}"
            addText(row, info, false)
            list.addView(row)
            list.addView(View(this).apply { setBackgroundColor(Color.parseColor("#E5E5E5")) }, LinearLayout.LayoutParams(-1, 1))
        }
    }

    private fun addText(parent: LinearLayout, value: String, bold: Boolean) {
        parent.addView(TextView(this).apply {
            text = value
            textSize = if (bold) 17f else 14f
            setTextColor(Color.parseColor(if (bold) "#291642" else "#777777"))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 8, 0, 4)
        })
    }
}
