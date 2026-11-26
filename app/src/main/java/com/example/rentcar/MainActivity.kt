package com.example.rentcar

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.widget.Button
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import com.example.rentcar.presentation.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: MainViewModel
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel = ViewModelProvider(this)[MainViewModel::class.java]

        setContentView(R.layout.activity_main)
        applyInsets(R.id.main)

        handler.postDelayed({
            checkInternet()
        }, 2500)
    }

    private fun checkInternet() {
        if (viewModel.hasInternet()) {
            showNextScreen()
        } else {
            showNoConnection()
        }
    }

    private fun showNoConnection() {
        setContentView(R.layout.activity_no_connection)
        applyInsets(R.id.noConnectionRoot)

        findViewById<Button>(R.id.retryButton)
            .setOnClickListener {
                checkInternet()
            }
    }

    private fun showNextScreen() {
        // Здесь подключим экран приветствия ViewPager2
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
        })
    }

    private fun applyInsets(rootId: Int) {
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(rootId)
        ) { v, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
