package com.example.rentcar.presentation.onboarding

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.rentcar.R

class OnboardingFragment : Fragment(R.layout.fragment_onboarding) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val image = view.findViewById<ImageView>(R.id.onboardingImage)
        val title = view.findViewById<TextView>(R.id.onboardingTitle)
        val description = view.findViewById<TextView>(R.id.onboardingDescription)

        when (requireArguments().getInt("position")) {
            0 -> {
                image.setImageResource(R.drawable.onboarding_1)
                title.text = "Аренда автомобилей"
                description.text = "Открой для себя удобный и доступный способ передвижения"
            }

            1 -> {
                image.setImageResource(R.drawable.onboarding_2)
                title.text = "Безопасно и удобно"
                description.text = "Арендуй автомобиль и наслаждайся его удобством"
            }

            2 -> {
                image.setImageResource(R.drawable.onboarding_3)
                title.text = "Лучшие предложения"
                description.text = "Выбирай понравившееся среди сотен доступных автомобилей"
            }
        }
    }

    companion object {
        fun newInstance(position: Int): OnboardingFragment {
            return OnboardingFragment().apply {
                arguments = Bundle().apply {
                    putInt("position", position)
                }
            }
        }
    }
}
