package com.example.smartanalyserbudget

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val nav = findViewById<BottomNavigationView>(R.id.bottomNav)
        // Ordre du menu : 0 Accueil, 1 Transactions, 2 Budget, 3 Statistiques, 4 Profil
        nav.setOnItemSelectedListener { item ->
            val index = (0 until nav.menu.size()).firstOrNull { nav.menu.getItem(it).itemId == item.itemId } ?: 0
            show(index)
            true
        }
        if (savedInstanceState == null) show(0)
    }

    private fun show(index: Int) {
        val fragment: Fragment = when (index) {
            0 -> HomeFragment()
            1 -> HistoryFragment()
            2 -> BudgetFragment()
            3 -> StatsFragment()
            else -> ProfileFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
