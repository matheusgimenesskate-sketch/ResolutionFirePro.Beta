package com.resolutionfirepro.app

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var conteudo: FrameLayout
    private lateinit var barra: LinearLayout
    private var fpsAtivo = false
    private var resolucao = "800x1600"
    private val resolucoes = listOf("1080x1920", "1080x1600", "1080x1440", "1080x1280", "800x1600")
    private val prefs by lazy { getSharedPreferences("dados", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fpsAtivo = prefs.getBoolean("fps", false)
        resolucao = prefs.getString("resolucao", "800x1600") ?: "800x1600"
        val raiz = LinearLayout(this)
        raiz.orientation = LinearLayout.VERTICAL
        raiz.setBackgroundColor(Color.BLACK)
        conteudo = FrameLayout(this)
        raiz.addView(conteudo, LinearLayout.LayoutParams(-1, 0, 1f))
        barra = LinearLayout(this)
        raiz.addView(barra)
        setContentView(raiz)
        mostrarInicio()
    }

    private fun appsAdicionados(): MutableSet<String> {
        return prefs.getStringSet("apps", emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    private fun fundo(cantos: Float, borda: Int = Color.DKGRAY): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(Color.rgb(12, 12, 12))
        d.cornerRadius = cantos
        d.setStroke(2, borda)
        return d
    }

    private fun texto(t: String, tam: Float, cor: Int = Color.WHITE, negrito: Boolean = false): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = tam
        tv.setTextColor(cor)
        tv.gravity = Gravity.CENTER
        if (negrito) tv.typeface = Typeface.DEFAULT_BOLD
        return tv
    }

    private fun badgeFps(): TextView {
        val tv = texto("60 FPS", 15f, Color.RED, true)
        tv.background = fundo(50f)
        tv.setPadding(35, 12, 35, 12)
        return tv
    }

    private fun mostrarInicio() {
        atualizarBarra(0)
        conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(45, 45, 45, 20)
        if (fpsAtivo) tela.addView(badgeFps(), LinearLayout.LayoutParams(-2, -2))
        val logo = texto("RESOLUTION\nFIRE PRO", 44f, Color.WHITE, true)
        logo.setPadding(0, 30, 0, 30)
        tela.addView(logo)
        val temShizuku = try {
            packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (e: Exception) { false }
        val status = texto(if (temShizuku) "Shizuku  ✓" else "Shizuku  ✕", 20f,
            if (temShizuku) Color.GREEN else Color.RED)
        status.background = fundo(60f, Color.WHITE)
        status.setPadding(45, 25, 45, 25)
        tela.addView(status, LinearLayout.LayoutParams(-2, -2))
        val adicionar = Button(this)
        adicionar.text = "adicionar\nAPP"
        adicionar.setTextColor(Color.WHITE)
        adicionar.background = fundo(60f)
        adicionar.setOnClickListener { mostrarSeletor() }
        val p = LinearLayout.LayoutParams(-2, -2)
        p.gravity = Gravity.CENTER_HORIZONTAL
        p.topMargin = 40
        tela.addView(adicionar, p)
        tela.addView(caixaApps())
        conteudo.addView(tela)
    }

    private fun caixaApps(): LinearLayout {
        val caixa = LinearLayout(this)
        caixa.orientation = LinearLayout.VERTICAL
        caixa.background = fundo(60f)
        caixa.setPadding(30, 30, 30, 30)
        val lp = LinearLayout.LayoutParams(-1, 750)
        lp.topMargin = 40
        caixa.layoutParams = lp
        val apps = appsAdicionados().toList()
        if (apps.isEmpty()) {
            caixa.gravity = Gravity.CENTER
            val mais = texto("+", 60f, Color.WHITE)
            mais.setOnClickListener { mostrarSeletor() }
            caixa.addView(mais)
        } else {
            for (linha in apps.chunked(3)) {
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                for (pacote in linha) row.addView(cardApp(pacote))
                repeat(3 - linha.size) {
                    row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                }
                caixa.addView(row)
            }
        }
        return caixa
    }

    private fun cardApp(pacote: String): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER
        card.background = fundo(35f)
        card.setPadding(15, 30, 15, 30)
        try {
            val info = packageManager.getApplicationInfo(pacote, 0)
            val icone = ImageView(this)
            icone.setImageDrawable(packageManager.getApplicationIcon(info))
            card.addView(icone, LinearLayout.LayoutParams(130, 130))
            card.addView(texto(packageManager.getApplicationLabel(info).toString(), 15f, Color.WHITE, true))
        } catch (e: Exception) {
            card.addView(texto(pacote, 13f))
        }
        card.addView(texto(resolucao, 14f, Color.RED, true))
        card.setOnClickListener {
            Toast.makeText(this, "Aplicar $resolucao via Shizuku: próxima etapa", Toast.LENGTH_SHORT).show()
        }
        card.setOnLongClickListener {
            val apps = appsAdicionados()
            apps.remove(pacote)
            prefs.edit().putStringSet("apps", apps).apply()
            mostrarInicio()
            true
        }
        val p = LinearLayout.LayoutParams(0, -2, 1f)
        p.setMargins(10, 10, 10, 10)
        card.layoutParams = p
        return card
    }

    private fun mostrarSeletor() {
        atualizarBarra(0)
        conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(45, 45, 45, 20)
        tela.addView(texto("ESCOLHA O APP", 28f, Color.WHITE, true))
        val voltar = Button(this)
        voltar.text = "← Voltar"
        voltar.setTextColor(Color.WHITE)
        voltar.background = fundo(60f)
        voltar.setOnClickListener { mostrarInicio() }
        tela.addView(voltar, LinearLayout.LayoutParams(-2, -2))
        val intent = Intent(Intent.ACTION_MAIN)
        intent.addCategory(Intent.CATEGORY_LAUNCHER)
        val jaAdicionados = appsAdicionados()
        val lista = packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .filter { it.activityInfo.packageName !in jaAdicionados }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        val coluna = LinearLayout(this)
        coluna.orientation = LinearLayout.VERTICAL
        for (item in lista) {
            val pacote = item.activityInfo.packageName
            val linha = LinearLayout(this)
            linha.orientation = LinearLayout.HORIZONTAL
            linha.gravity = Gravity.CENTER_VERTICAL
            linha.background = fundo(35f)
            linha.setPadding(30, 25, 30, 25)
            val icone = ImageView(this)
            icone.setImageDrawable(item.loadIcon(packageManager))
            linha.addView(icone, LinearLayout.LayoutParams(110, 110))
            val nome = texto(item.loadLabel(packageManager).toString(), 18f)
            nome.gravity = Gravity.CENTER_VERTICAL
            nome.setPadding(35, 0, 0, 0)
            linha.addView(nome)
            linha.setOnClickListener {
                val apps = appsAdicionados()
                apps.add(pacote)
                prefs.edit().putStringSet("apps", apps).apply()
                mostrarInicio()
            }
            val p = LinearLayout.LayoutParams(-1, -2)
            p.setMargins(0, 10, 0, 10)
            linha.layoutParams = p
            coluna.addView(linha)
        }
        val rolagem = ScrollView(this)
        rolagem.addView(coluna)
        tela.addView(rolagem, LinearLayout.LayoutParams(-1, 0, 1f))
        conteudo.addView(tela)
    }

    private fun mostrarConfiguracoes() {
        atualizarBarra(1)
        conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(45, 45, 45, 20)
        if (fpsAtivo) tela.addView(badgeFps(), LinearLayout.LayoutParams(-2, -2))
        tela.addView(texto("CONFIGURAÇÕES", 34f, Color.WHITE, true))
        tela.addView(texto("ESTICAR TELA", 20f).apply { setPadding(0, 70, 0, 30) })
        val caixa = LinearLayout(this)
        caixa.orientation = LinearLayout.VERTICAL
        caixa.background = fundo(35f)
        caixa.setPadding(35, 45, 35, 35)
        val atual = texto("Atual: $resolucao", 16f, Color.LTGRAY)
        val slider = SeekBar(this)
        slider.max = resolucoes.size - 1
        slider.progress = resolucoes.indexOf(resolucao).coerceAtLeast(0)
        slider.progressTintList = ColorStateList.valueOf(Color.RED)
        slider.thumbTintList = ColorStateList.valueOf(Color.RED)
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progresso: Int, doUsuario: Boolean) {
                resolucao = resolucoes[progresso]
                atual.text = "Atual: $resolucao"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        caixa.addView(slider)
        val rotulos = LinearLayout(this)
        rotulos.orientation = LinearLayout.HORIZONTAL
        for (r in resolucoes) rotulos.addView(texto(r, 11f, Color.LTGRAY), LinearLayout.LayoutParams(0, -2, 1f))
        caixa.addView(rotulos)
        caixa.addView(atual.apply { setPadding(0, 30, 0, 0) })
        tela.addView(caixa)
        val botoes = LinearLayout(this)
        botoes.orientation = LinearLayout.HORIZONTAL
        botoes.setPadding(0, 50, 0, 0)
        val salvar = Button(this)
        salvar.text = "SALVAR"
        salvar.setTextColor(Color.WHITE)
        salvar.background = fundo(70f, Color.WHITE)
        salvar.setOnClickListener {
            prefs.edit().putString("resolucao", resolucao).apply()
            Toast.makeText(this, "Resolução $resolucao salva", Toast.LENGTH_SHORT).show()
        }
        val restaurar = Button(this)
        restaurar.text = "RESTAURAR"
        restaurar.setTextColor(Color.LTGRAY)
        restaurar.background = fundo(70f)
        restaurar.setOnClickListener {
            resolucao = "1080x2400"
            prefs.edit().putString("resolucao", resolucao).apply()
            Toast.makeText(this, "Resolução restaurada", Toast.LENGTH_SHORT).show()
            mostrarConfiguracoes()
        }
        botoes.addView(salvar, LinearLayout.LayoutParams(0, -2, 1f))
        botoes.addView(restaurar, LinearLayout.LayoutParams(0, -2, 1f))
        tela.addView(botoes)
        tela.addView(texto("ATIVAR CONTADOR DE FPS", 19f).apply { setPadding(0, 80, 0, 25) })
        val interruptor = Switch(this)
        interruptor.isChecked = fpsAtivo
        interruptor.setOnCheckedChangeListener { _, ligado ->
            fpsAtivo = ligado
            prefs.edit().putBoolean("fps", ligado).apply()
            mostrarConfiguracoes()
        }
        val p = LinearLayout.LayoutParams(-2, -2)
        p.gravity = Gravity.CENTER_HORIZONTAL
        tela.addView(interruptor, p)
        conteudo.addView(tela)
    }

    private fun atualizarBarra(ativa: Int) {
        barra.removeAllViews()
        barra.orientation = LinearLayout.HORIZONTAL
        barra.gravity = Gravity.CENTER
        barra.background = fundo(120f)
        barra.setPadding(20, 20, 20, 20)
        barra.addView(botaoNav("⌂", ativa == 0) { mostrarInicio() })
        val espaco = View(this)
        barra.addView(espaco, LinearLayout.LayoutParams(250, 1))
        barra.addView(botaoNav("⚙", ativa == 1) { mostrarConfiguracoes() })
    }

    private fun botaoNav(icone: String, ativo: Boolean, aoClicar: () -> Unit): TextView {
        val tv = texto(icone, 30f, if (ativo) Color.WHITE else Color.GRAY)
        val circulo = GradientDrawable()
        circulo.shape = GradientDrawable.OVAL
        circulo.setColor(Color.BLACK)
        circulo.setStroke(if (ativo) 4 else 2, if (ativo) Color.WHITE else Color.DKGRAY)
        tv.background = circulo
        tv.setOnClickListener { aoClicar() }
        tv.layoutParams = LinearLayout.LayoutParams(180, 180)
        return tv
    }
}
