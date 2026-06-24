package com.iphonecaller.app.ui.dialer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.iphonecaller.app.databinding.FragmentDialerBinding

class DialerFragment : Fragment() {

    private var _binding: FragmentDialerBinding? = null
    private val binding get() = _binding!!
    private val dialedNumber = StringBuilder()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDialerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefilledNumber = arguments?.getString(ARG_NUMBER) ?: ""
        if (prefilledNumber.isNotBlank()) {
            dialedNumber.append(prefilledNumber)
            binding.tvDialedNumber.text = dialedNumber.toString()
        }

        val digitButtons = mapOf(
            binding.btn0 to "0", binding.btn1 to "1", binding.btn2 to "2",
            binding.btn3 to "3", binding.btn4 to "4", binding.btn5 to "5",
            binding.btn6 to "6", binding.btn7 to "7", binding.btn8 to "8",
            binding.btn9 to "9", binding.btnStar to "*", binding.btnHash to "#",
            binding.btnPlus to "+"
        )

        digitButtons.forEach { (button, digit) ->
            button.setOnClickListener {
                dialedNumber.append(digit)
                binding.tvDialedNumber.text = dialedNumber.toString()
            }
        }

        binding.btnBackspace.setOnClickListener {
            if (dialedNumber.isNotEmpty()) {
                dialedNumber.deleteCharAt(dialedNumber.length - 1)
                binding.tvDialedNumber.text = dialedNumber.toString()
            }
        }

        binding.btnBackspace.setOnLongClickListener {
            dialedNumber.clear()
            binding.tvDialedNumber.text = ""
            true
        }

        binding.btnCall.setOnClickListener {
            val number = dialedNumber.toString()
            if (number.isNotBlank()) {
                val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
                startActivity(callIntent)
            }
        }

        binding.btnCall.setOnLongClickListener {
            // Long press on call button opens voicemail
            val vmIntent = Intent(Intent.ACTION_CALL, Uri.parse("voicemail:"))
            startActivity(vmIntent)
            true
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_NUMBER = "number"

        fun newInstance(number: String = "") = DialerFragment().apply {
            arguments = Bundle().apply { putString(ARG_NUMBER, number) }
        }
    }
}
