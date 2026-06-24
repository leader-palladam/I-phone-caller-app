package com.iphonecaller.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.navigation.NavigationBarView
import com.iphonecaller.app.databinding.ActivityMainBinding
import com.iphonecaller.app.ui.contacts.ContactsFragment
import com.iphonecaller.app.ui.dialer.DialerFragment
import com.iphonecaller.app.ui.recents.RecentsFragment
import com.iphonecaller.app.ui.settings.SettingsFragment
import com.iphonecaller.app.util.PermissionManager

class MainActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.setOnItemSelectedListener(this)

        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_dialer
        }

        handleIntent(intent)
        checkDefaultDialer()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data: Uri? = intent?.data
        if (data?.scheme == "tel") {
            val number = data.schemeSpecificPart
            showDialer(number)
        }
        if (intent?.getStringExtra("reminder_caller") != null) {
            val name = intent.getStringExtra("reminder_caller") ?: ""
            val number = intent.getStringExtra("reminder_number") ?: ""
            showReminderDialog(name, number)
        }
    }

    private fun showDialer(number: String = "") {
        val fragment = DialerFragment.newInstance(number)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
        binding.bottomNav.selectedItemId = R.id.nav_dialer
    }

    private fun showReminderDialog(name: String, number: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Call Reminder")
            .setMessage("You asked to be reminded to call ${name.ifBlank { number }}")
            .setPositiveButton("Call now") { _, _ ->
                val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
                startActivity(callIntent)
            }
            .setNegativeButton("Dismiss", null)
            .show()
    }

    private fun checkDefaultDialer() {
        if (!PermissionManager.isDefaultDialer(this)) {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Set as Default Dialer")
                .setMessage(
                    "To use all features (answer calls, call screening, hold, merge), " +
                    "this app needs to be your default phone app."
                )
                .setPositiveButton("Set as Default") { _, _ ->
                    startActivity(PermissionManager.requestDefaultDialerIntent(this))
                }
                .setNegativeButton("Not Now", null)
                .show()
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val fragment: Fragment = when (item.itemId) {
            R.id.nav_dialer -> DialerFragment.newInstance()
            R.id.nav_recents -> RecentsFragment()
            R.id.nav_contacts -> ContactsFragment()
            R.id.nav_settings -> SettingsFragment()
            else -> return false
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
        return true
    }
}
