package br.com.crsoftware.frases

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.random.Random

class MainActivity : Activity() {

    companion object {
        const val PREFS = "frases_cr"
        const val KEY_FAV = "favoritos"
        const val KEY_RECENT = "recentes"
        const val KEY_ONLINE = "frases_online"
        const val ORANGE = "#FF6B00"
        const val BG = "#121212"
        const val CARD = "#1E1E1E"
        const val NAV_BG = "#1A1A1A"
        const val MUTED = "#B0B0B0"
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var container: FrameLayout
    private lateinit var searchBar: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var tabViews: List<TextView>

    private var currentTab = 0 // 0 Hoje, 1 Populares, 2 Recentes, 3 Salvas
    private var searchMode = false
    private var searchQuery = ""
    private var currentTodayId = -1
    private var onlinePhrases: List<Phrase> = emptyList()
    private var fetching = false

    /** Todas as frases: as 36 embutidas + as baixadas da internet (guardadas no aparelho). */
    private fun allPhrases(): List<Phrase> = PhraseData.all + onlinePhrases

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        onlinePhrases = OnlineQuotes.decode(prefs.getString(KEY_ONLINE, null))
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.container)
        searchBar = findViewById(R.id.search_bar)
        searchInput = findViewById(R.id.search_input)

        tabViews = listOf(
            findViewById(R.id.tab_hoje),
            findViewById(R.id.tab_populares),
            findViewById(R.id.tab_recentes),
            findViewById(R.id.tab_salvas)
        )
        tabViews.forEachIndexed { i, tv -> tv.setOnClickListener { showTab(i) } }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString() ?: ""
                showTab(1, keepSearch = true)
            }
        })
        findViewById<TextView>(R.id.search_close).setOnClickListener { closeSearch() }

        findViewById<View>(R.id.nav_inicio).setOnClickListener { closeSearch(); showTab(0) }
        findViewById<View>(R.id.nav_buscar).setOnClickListener { openSearch() }
        findViewById<View>(R.id.nav_mais).setOnClickListener { randomPhrase() }
        findViewById<View>(R.id.nav_salvas).setOnClickListener { closeSearch(); showTab(3) }
        findViewById<View>(R.id.nav_perfil).setOnClickListener { closeSearch(); showAbout() }

        currentTodayId = PhraseLogic.phraseOfDayIndex(
            PhraseLogic.todayEpochDay(System.currentTimeMillis()),
            allPhrases().size
        )
        markViewed(currentTodayId)
        showTab(0)
        fetchOnline(manual = false) // baixa frases novas se tiver internet
        CrAds.iniciar(this) // banner CR Ads acima da navegação inferior
    }

    // ---------- estado ----------

    private fun favorites(): MutableSet<Int> =
        StoreLogic.decodeInts(prefs.getString(KEY_FAV, null)).toMutableSet()

    private fun saveFavorites(fav: Set<Int>) {
        prefs.edit().putString(KEY_FAV, StoreLogic.encodeInts(fav)).apply()
    }

    private fun recents(): List<Int> =
        StoreLogic.decodeInts(prefs.getString(KEY_RECENT, null))

    private fun markViewed(id: Int) {
        val updated = StoreLogic.addRecent(recents(), id)
        prefs.edit().putString(KEY_RECENT, StoreLogic.encodeInts(updated)).apply()
    }

    private fun toggleFavorite(id: Int) {
        val fav = favorites()
        val nowSaved = !fav.contains(id)
        saveFavorites(StoreLogic.toggleFavorite(fav, id))
        Toast.makeText(
            this,
            if (nowSaved) "Frase salva nos favoritos" else "Frase removida dos favoritos",
            Toast.LENGTH_SHORT
        ).show()
        refreshCurrent()
    }

    // ---------- busca na internet ----------

    @Suppress("DEPRECATION")
    private fun hasInternet(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val info = cm.activeNetworkInfo
        return info != null && info.isConnected
    }

    /**
     * Baixa frases novas da internet (ZenQuotes, em inglês) e guarda no aparelho.
     * Sem internet, ou se a busca falhar, o app continua com as frases salvas.
     */
    private fun fetchOnline(manual: Boolean) {
        if (fetching) return
        if (!hasInternet()) {
            if (manual) {
                Toast.makeText(this, "Sem internet — mostrando as frases salvas", Toast.LENGTH_SHORT).show()
            }
            return
        }
        fetching = true
        Thread {
            val fetched = try {
                OnlineQuotes.fetch()
            } catch (e: Exception) {
                try {
                    OnlineQuotes.fetch(OnlineQuotes.URL_RANDOM)
                } catch (e2: Exception) {
                    null
                }
            }
            runOnUiThread {
                fetching = false
                if (fetched.isNullOrEmpty()) {
                    Toast.makeText(this, "Sem internet — mostrando as frases salvas", Toast.LENGTH_SHORT).show()
                } else {
                    val merged = OnlineQuotes.merge(PhraseData.all, onlinePhrases + fetched)
                    val newOnline = merged.drop(PhraseData.all.size)
                    val added = newOnline.size - onlinePhrases.size
                    onlinePhrases = newOnline
                    prefs.edit().putString(KEY_ONLINE, OnlineQuotes.encode(onlinePhrases)).apply()
                    // A frase do dia pode passar a ser uma das frases novas.
                    currentTodayId = PhraseLogic.phraseOfDayIndex(
                        PhraseLogic.todayEpochDay(System.currentTimeMillis()),
                        allPhrases().size
                    )
                    Toast.makeText(
                        this,
                        if (added > 0) "$added frases novas baixadas!" else "Frases já atualizadas!",
                        Toast.LENGTH_SHORT
                    ).show()
                    refreshCurrent()
                }
            }
        }.start()
    }

    // ---------- navegação ----------

    private fun showTab(index: Int, keepSearch: Boolean = false) {
        currentTab = index
        if (!keepSearch) closeSearch()
        tabViews.forEachIndexed { i, tv ->
            val selected = i == index
            tv.setTextColor(Color.parseColor(if (selected) ORANGE else MUTED))
            tv.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
        }
        when (index) {
            0 -> showToday()
            1 -> showList(
                PhraseLogic.search(allPhrases(), if (searchMode) searchQuery else ""),
                title = if (searchMode && searchQuery.isNotBlank()) "Resultados para “$searchQuery”" else null,
                emptyText = "Nenhuma frase encontrada."
            )
            2 -> showList(recents(), title = null, emptyText = "Você ainda não viu nenhuma frase.\nVolte na aba Hoje.")
            3 -> showList(
                favorites().sorted(),
                title = null,
                emptyText = "Você ainda não salvou nenhuma frase.\nToque em “Salvar” numa frase para guardar aqui."
            )
        }
    }

    private fun refreshCurrent() {
        if (currentTab == 4) showAbout() else showTab(currentTab, keepSearch = searchMode)
    }

    private fun openSearch() {
        searchMode = true
        searchBar.visibility = View.VISIBLE
        searchInput.requestFocus()
        showTab(1, keepSearch = true)
    }

    private fun closeSearch() {
        if (!searchMode) return
        searchMode = false
        searchQuery = ""
        searchInput.setText("")
        searchBar.visibility = View.GONE
    }

    private fun randomPhrase() {
        val size = allPhrases().size
        var next = Random.nextInt(size)
        if (size > 1) while (next == currentTodayId) next = Random.nextInt(size)
        currentTodayId = next
        markViewed(next)
        closeSearch()
        showTab(0)
    }

    // ---------- telas ----------

    private fun showToday() {
        val phrase = allPhrases()[currentTodayId]
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        // Cartão grande com fundo de montanha/lago.
        val card = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(430)
            )
        }
        val bg = QuoteBackgroundView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(20), dp(20), dp(20), dp(22))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val aspas = TextView(this).apply {
            text = "“"
            textSize = 64f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        }
        val texto = TextView(this).apply {
            text = phrase.text
            textSize = 23f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        }
        val autor = TextView(this).apply {
            text = "— ${phrase.author}"
            textSize = 16f
            setTextColor(Color.parseColor("#FFD9B0"))
            setPadding(0, dp(12), 0, 0)
        }
        overlay.addView(aspas)
        overlay.addView(texto)
        overlay.addView(autor)
        card.addView(bg)
        card.addView(overlay)
        inner.addView(card)

        val fav = favorites().contains(currentTodayId)
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, 0)
        }
        val shareBtn = actionButton("Compartilhar", orange = true).apply {
            setOnClickListener { sharePhrase(currentTodayId) }
        }
        val saveBtn = actionButton(if (fav) "♥ Salva" else "☆ Salvar", orange = false).apply {
            setOnClickListener { toggleFavorite(currentTodayId) }
        }
        val otherBtn = actionButton("Outra frase", orange = false).apply {
            setOnClickListener { randomPhrase() }
        }
        buttons.addView(shareBtn, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
            marginEnd = dp(8)
        })
        buttons.addView(saveBtn, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
            marginEnd = dp(8)
        })
        buttons.addView(otherBtn, LinearLayout.LayoutParams(0, dp(52), 1f))
        inner.addView(buttons)

        val updateBtn = actionButton("⟳ Atualizar frases (internet)", orange = false).apply {
            setOnClickListener { fetchOnline(manual = true) }
        }
        inner.addView(updateBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(12) })

        val hint = TextView(this).apply {
            text = "Frase do dia — muda todos os dias. Toque em “Outra frase” para sortear uma diferente. " +
                "Com internet, “Atualizar frases” baixa frases novas (em inglês) que entram na lista de Populares."
            textSize = 13f
            setTextColor(Color.parseColor(MUTED))
            setPadding(0, dp(14), 0, 0)
        }
        inner.addView(hint)

        scroll.addView(inner)
        root.addView(scroll)
        container.removeAllViews()
        container.addView(root)
    }

    private fun showList(ids: List<Int>, title: String?, emptyText: String) {
        val scroll = ScrollView(this)
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        if (title != null) {
            inner.addView(TextView(this).apply {
                text = title
                textSize = 16f
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 0, 0, dp(12))
            })
        }
        if (ids.isEmpty()) {
            inner.addView(TextView(this).apply {
                text = emptyText
                textSize = 16f
                setTextColor(Color.parseColor(MUTED))
                gravity = Gravity.CENTER
                setPadding(0, dp(40), 0, 0)
            })
        } else {
            ids.forEach { id -> inner.addView(phraseCard(id)) }
        }
        scroll.addView(inner)
        container.removeAllViews()
        container.addView(scroll)
    }

    private fun phraseCard(id: Int): LinearLayout {
        val phrase = allPhrases()[id]
        val fav = favorites().contains(id)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.card_bg)
            setPadding(dp(16), dp(16), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        card.addView(TextView(this).apply {
            text = "“${phrase.text}”"
            textSize = 17f
            setTextColor(Color.WHITE)
        })
        card.addView(TextView(this).apply {
            text = "— ${phrase.author}"
            textSize = 14f
            setTextColor(Color.parseColor(MUTED))
            setPadding(0, dp(8), 0, dp(10))
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val shareBtn = smallButton("Compartilhar").apply {
            setOnClickListener { sharePhrase(id) }
        }
        val saveBtn = smallButton(if (fav) "♥ Salva" else "☆ Salvar").apply {
            setOnClickListener { toggleFavorite(id) }
        }
        row.addView(shareBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)
        ).apply { marginEnd = dp(10) })
        row.addView(saveBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)
        ))
        card.addView(row)
        card.setOnClickListener {
            currentTodayId = id
            markViewed(id)
            closeSearch()
            showTab(0)
        }
        return card
    }

    private fun showAbout() {
        currentTab = 4
        tabViews.forEach { tv ->
            tv.setTextColor(Color.parseColor(MUTED))
            tv.setTypeface(null, Typeface.NORMAL)
        }
        val scroll = ScrollView(this)
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
        }
        inner.addView(TextView(this).apply {
            text = "Frases C.R"
            textSize = 26f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        })
        inner.addView(TextView(this).apply {
            text = "Frases motivacionais para o seu dia, da C.R Software. " +
                "As 36 frases embutidas funcionam sem internet. Com internet, o app baixa " +
                "frases novas (em inglês, da ZenQuotes) que ficam guardadas no próprio aparelho."
            textSize = 15f
            setTextColor(Color.parseColor(MUTED))
            setPadding(0, dp(10), 0, dp(20))
        })
        inner.addView(TextView(this).apply {
            text = "C.R Software"
            textSize = 18f
            setTextColor(Color.parseColor(ORANGE))
            setTypeface(null, Typeface.BOLD)
        })
        val emailBtn = actionButton("unbrellagames@gmail.com", orange = false).apply {
            setOnClickListener {
                startActivity(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:unbrellagames@gmail.com"))
                )
            }
        }
        val siteBtn = actionButton("crsoftwarenews.pages.dev", orange = true).apply {
            setOnClickListener {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://crsoftwarenews.pages.dev"))
                )
            }
        }
        inner.addView(emailBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(12) })
        inner.addView(siteBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(12) })
        inner.addView(TextView(this).apply {
            text = "Versão 1.1"
            textSize = 13f
            setTextColor(Color.parseColor(MUTED))
            setPadding(0, dp(20), 0, 0)
        })
        scroll.addView(inner)
        container.removeAllViews()
        container.addView(scroll)
    }

    // ---------- ações ----------

    private fun sharePhrase(id: Int) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, PhraseLogic.shareText(allPhrases()[id]))
        }
        startActivity(Intent.createChooser(intent, "Compartilhar frase"))
    }

    // ---------- helpers de UI ----------

    private fun actionButton(label: String, orange: Boolean): Button =
        Button(this).apply {
            text = label
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setBackgroundResource(if (orange) R.drawable.btn_laranja else R.drawable.btn_escuro)
            setTextColor(if (orange) Color.WHITE else Color.parseColor("#FFD9B0"))
        }

    private fun smallButton(label: String): Button =
        Button(this).apply {
            text = label
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setBackgroundResource(R.drawable.btn_escuro)
            setTextColor(Color.parseColor("#FFD9B0"))
            setPadding(dp(14), 0, dp(14), 0)
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
