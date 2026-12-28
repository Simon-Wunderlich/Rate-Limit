package com.sorryhorse.RateLimit.Pages.main.components

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.View.GONE
import android.view.View.VISIBLE
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.*
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.sorryhorse.RateLimit.R
import com.sorryhorse.RateLimit.services.AppService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale.getDefault
import kotlin.time.Duration.Companion.milliseconds

class AppList(private var selectedApps: Set<String>) : DialogFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.app_list, container, false)

    }

    val apps: MutableList<AppCard> = mutableListOf()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val button = view.findViewById<Button>(R.id.ok_button)
        val searchButton = view.findViewById<ImageView>(R.id.search)
        val searchBar = view.findViewById<EditText>(R.id.search_bar)
        val title = view.findViewById<TextView>(R.id.title)

        button.setOnClickListener {
            val result = Bundle().apply {
                putSerializable("apps", ArrayList(selectedApps))
            }
            parentFragmentManager.setFragmentResult("blockedApps", result)
            dismiss()
        }

        searchButton.setOnClickListener {
            searchBar.visibility = VISIBLE
            searchBar.requestFocus()

            title.visibility = GONE
        }

        searchBar.doOnTextChanged { text, _, _, _ ->
            onSearch(text.toString(), view)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            delay(50.milliseconds)
            val list = view.findViewById<LinearLayout>(R.id.list)

            val appService = AppService(view.context)

            appService.forEach { app ->
                val card = AppCard(view.context)
                card.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, WRAP_CONTENT)
                card.setData(app, selectedApps.contains(app.id))
                card.setOnClickListener {
                    card.toggleSelected()
                    if (selectedApps.contains(app.id))
                        selectedApps = selectedApps.minus(app.id)
                    else
                        selectedApps = selectedApps.plus(app.id)
                }
                list.addView(card)
                apps.add(card)
            }
            val loadingIndicator = view.findViewById<ProgressBar>(R.id.loading)
            loadingIndicator.visibility = GONE
        }
    }

    fun onSearch(query: String, view: View) {
        val list = view.findViewById<LinearLayout>(R.id.list)
        list.removeAllViews()
        for (app in apps) {
            if (app.getName().lowercase(getDefault()).contains(query)) {
                list.addView(app)
            }
        }
    }

    override fun onResume() {
        super.onResume()

        dialog?.window?.let { window ->
            val params = window.attributes
            params.width = WindowManager.LayoutParams.MATCH_PARENT
            window.attributes = params
        }

        if (context == null)
            return


    }

    companion object {
        const val TAG: String = "AppList"
    }
}
