package com.iphonecaller.app.ui.contacts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.iphonecaller.app.databinding.FragmentContactsBinding
import com.iphonecaller.app.databinding.ItemCallLogBinding

data class Contact(val id: Long, val name: String, val number: String, val starred: Boolean)

class ContactsFragment : Fragment() {

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!
    private var allContacts = listOf<Contact>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContactsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            loadContacts()
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS)
        }

        binding.searchInput.addTextChangedListener { text ->
            val query = text.toString().lowercase()
            val filtered = if (query.isBlank()) allContacts
            else allContacts.filter {
                it.name.lowercase().contains(query) || it.number.contains(query)
            }
            updateList(filtered)
        }

        binding.btnFavoritesFilter.setOnClickListener {
            val starred = allContacts.filter { it.starred }
            updateList(starred)
        }
    }

    private fun loadContacts() {
        val contacts = mutableListOf<Contact>()
        val cursor = requireContext().contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.STARRED
            ),
            null, null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )
        cursor?.use {
            val seenIds = mutableSetOf<Long>()
            while (it.moveToNext()) {
                val id = it.getLong(0)
                if (seenIds.add(id)) {
                    contacts.add(
                        Contact(
                            id = id,
                            name = it.getString(1) ?: "",
                            number = it.getString(2) ?: "",
                            starred = it.getInt(3) == 1
                        )
                    )
                }
            }
        }
        allContacts = contacts
        updateList(contacts)
    }

    private fun updateList(contacts: List<Contact>) {
        binding.recyclerView.adapter = ContactsAdapter(contacts) { number ->
            startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")))
        }
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, results: IntArray) {
        if (req == REQ_CONTACTS && results.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            loadContacts()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val REQ_CONTACTS = 102
    }
}

class ContactsAdapter(
    private val contacts: List<Contact>,
    private val onCallClick: (String) -> Unit
) : RecyclerView.Adapter<ContactsAdapter.VH>() {

    inner class VH(val binding: ItemCallLogBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemCallLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun getItemCount() = contacts.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val contact = contacts[position]
        with(holder.binding) {
            tvName.text = contact.name
            tvNumber.text = contact.number
            tvDate.text = if (contact.starred) "★" else ""
            tvCallType.text = ""
            tvName.setTextColor(android.graphics.Color.WHITE)
            root.setOnClickListener { onCallClick(contact.number) }
        }
    }
}
