package com.iphonecaller.app.ui.recents

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.iphonecaller.app.databinding.FragmentRecentsBinding
import com.iphonecaller.app.databinding.ItemCallLogBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CallLogEntry(
    val name: String,
    val number: String,
    val type: Int,
    val date: Long,
    val duration: Long
)

class RecentsFragment : Fragment() {

    private var _binding: FragmentRecentsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecentsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            loadCallLog()
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG), REQ_CALL_LOG)
        }

        binding.tabAll.setOnClickListener {
            binding.tabAll.isSelected = true
            binding.tabMissed.isSelected = false
            loadCallLog()
        }

        binding.tabMissed.setOnClickListener {
            binding.tabAll.isSelected = false
            binding.tabMissed.isSelected = true
            loadCallLog(missedOnly = true)
        }
    }

    private fun loadCallLog(missedOnly: Boolean = false) {
        val entries = mutableListOf<CallLogEntry>()
        val selection = if (missedOnly) "${CallLog.Calls.TYPE} = ${CallLog.Calls.MISSED_TYPE}" else null
        val cursor = requireContext().contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            ),
            selection, null,
            "${CallLog.Calls.DATE} DESC"
        )
        cursor?.use {
            while (it.moveToNext()) {
                entries.add(
                    CallLogEntry(
                        name = it.getString(0) ?: "",
                        number = it.getString(1) ?: "",
                        type = it.getInt(2),
                        date = it.getLong(3),
                        duration = it.getLong(4)
                    )
                )
            }
        }
        binding.recyclerView.adapter = CallLogAdapter(entries) { number ->
            startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")))
        }
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, results: IntArray) {
        if (req == REQ_CALL_LOG && results.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            loadCallLog()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val REQ_CALL_LOG = 101
    }
}

class CallLogAdapter(
    private val entries: List<CallLogEntry>,
    private val onCallClick: (String) -> Unit
) : RecyclerView.Adapter<CallLogAdapter.VH>() {

    private val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

    inner class VH(val binding: ItemCallLogBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemCallLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun getItemCount() = entries.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val entry = entries[position]
        with(holder.binding) {
            tvName.text = entry.name.ifBlank { entry.number }
            tvNumber.text = entry.number
            tvDate.text = sdf.format(Date(entry.date))

            val typeIcon = when (entry.type) {
                CallLog.Calls.INCOMING_TYPE -> "↙"
                CallLog.Calls.OUTGOING_TYPE -> "↗"
                CallLog.Calls.MISSED_TYPE -> "✕"
                CallLog.Calls.BLOCKED_TYPE -> "🚫"
                else -> "•"
            }
            tvCallType.text = typeIcon

            val missedColor = if (entry.type == CallLog.Calls.MISSED_TYPE)
                android.graphics.Color.RED else android.graphics.Color.WHITE
            tvName.setTextColor(missedColor)

            root.setOnClickListener { onCallClick(entry.number) }
        }
    }
}
