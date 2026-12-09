package com.example.rentcar

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import com.google.android.material.button.MaterialButton

class BookingSuccessActivity : BaseRentalActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setup(R.layout.activity_booking_success, "Удачной поездки", false)
        findViewById<MaterialButton>(R.id.btnSuccessHome).setOnClickListener { go(false) }
        findViewById<MaterialButton>(R.id.btnSuccessBookings).setOnClickListener { go(true) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { go(false) }
        })
    }

    private fun go(bookings: Boolean) {
        val main = Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (bookings) startActivities(arrayOf(main, Intent(this, BookingsActivity::class.java))) else startActivity(main)
        finish()
    }
}
