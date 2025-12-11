package com.cookandroid.home2   // ← 여기!

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val btnWater = findViewById<ImageButton>(R.id.btnWater)
        val btnSteps = findViewById<ImageButton>(R.id.btnSteps)

        btnWater.setOnClickListener {
            Toast.makeText(this, "물 마시기 클릭 💧", Toast.LENGTH_SHORT).show()
        }
        btnSteps.setOnClickListener {
            Toast.makeText(this, "걸음 달성 클릭 👣", Toast.LENGTH_SHORT).show()
        }
    }
}


