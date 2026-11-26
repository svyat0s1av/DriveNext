
package com.example.rentcar

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import com.example.rentcar.presentation.MainViewModel
import com.example.rentcar.presentation.onboarding.OnboardingAdapter
import android.content.Intent

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: MainViewModel
    private val handler = Handler(Looper.getMainLooper())

    private val preferences by lazy {
        getSharedPreferences("app_preferences", MODE_PRIVATE)
    }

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

        val onboardingCompleted = preferences.getBoolean(
            "onboarding_completed",
            false
        )

        if (onboardingCompleted) {
            showAuthScreen()
            return
        }

        setContentView(R.layout.activity_onboarding)
        applyInsets(R.id.onboardingRoot)

        val viewPager = findViewById<ViewPager2>(R.id.viewPager)
        val nextButton = findViewById<Button>(R.id.nextButton)
        val skipButton = findViewById<TextView>(R.id.skipButton)

        val indicators = listOf(
            findViewById<View>(R.id.indicator1),
            findViewById<View>(R.id.indicator2),
            findViewById<View>(R.id.indicator3)
        )

        viewPager.adapter = OnboardingAdapter(this)

        viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {

                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)

                    nextButton.text = if (position == 2) {
                        "Поехали"
                    } else {
                        "Далее"
                    }

                    indicators.forEachIndexed { index, indicator ->

                        indicator.setBackgroundColor(
                            Color.parseColor(
                                if (index == position) "#291642"
                                else "#E5E5E5"
                            )
                        )

                        val width = if (index == position) 32 else 16
                        val params = indicator.layoutParams

                        params.width =
                            (width * resources.displayMetrics.density).toInt()

                        indicator.layoutParams = params
                    }
                }
            }
        )

        nextButton.setOnClickListener {
            if (viewPager.currentItem < 2) {
                viewPager.currentItem += 1
            } else {
                finishOnboarding()
            }
        }

        skipButton.setOnClickListener {
            finishOnboarding()
        }
    }


    private fun finishOnboarding() {

        val saved = getSharedPreferences(
            "app_preferences",
            MODE_PRIVATE
        ).edit()
            .putBoolean("onboarding_completed", true)
            .commit()

        if (saved) {
            showAuthScreen()
        }
    }


    private fun showAuthScreen() {
        startActivity(Intent(this, AuthActivity::class.java))
        finish()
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
