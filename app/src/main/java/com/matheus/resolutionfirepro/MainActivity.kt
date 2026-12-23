package com.resolutionfirepro.app

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var conteudo: FrameLayout
    private var fpsAtivo = true
    private var resolucao = "800x1600"
    private val resolucoes = listOf("1080x1920", "1080x1600", "1080x1440", "1080x1280", "800x1600")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raiz = LinearLayout(this)
        raiz.orientation = LinearLayout.VERTICAL
        raiz.setBackgroundColor(Color.BLACK)
        conteudo = FrameLayout(this)
        raiz.addView(conteudo, LinearLayout.LayoutParams(-1, 0, 1f))
        raiz.addView(barraInferior())
        setContentView(raiz)
        mostrarInicio()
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
        conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(45, 45, 45, 20)
        if (fpsAtivo) tela.addView(badgeFps(), LinearLayout.LayoutParams(-2, -2))
        val logo = texto("RESOLUTION\nFIRE PRO", 44f, Color.WHITE, true)
        logo.setPadding(0, 40, 0, 40)
        tela.addView(logo)
        val temShizuku = try {
            packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (e: PackageManager.NameNotFoundException) { false }
        val status = texto(if (temShizuku) "Shizuku  ✓" else "Shizuku  ✕", 20f,
            if (temShizuku) Color.GREEN else Color.RED)
        status.background = fundo(60f, Color.WHITE)
        status.setPadding(45, 25, 45, 25)
        tela.addView(status, LinearLayout.LayoutParams(-2, -2))
        val adicionar = Button(this)
        adicionar.text = "adicionar\nAPP"
        adicionar.setTextColor(Color.WHITE)
        adicionar.background = fundo(60f)
        adicionar.setOnClickListener {
            Toast.makeText(this, "Seletor de apps vem na próxima etapa", Toast.LENGTH_SHORT).show()
        }
        val p = LinearLayout.LayoutParams(-2, -2)
        p.gravity = Gravity.CENTER_HORIZONTAL
        p.topMargin = 45
        tela.addView(adicionar, p)
        val cards = LinearLayout(this)
        cards.orientation = LinearLayout.HORIZONTAL
        cards.setPadding(0, 45, 0, 0)
        cards.addView(cardJogo("⬡", "Brawl Stars"))
        cards.addView(cardJogo("🔥", "Free Fire"))
        cards.addView(cardJogo("+", ""))
        tela.addView(cards)
        conteudo.addView(tela)
    }

    private fun cardJogo(icone: String, nome: String): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER
        card.background = fundo(35f)
        card.setPadding(15, 35, 15, 35)
        card.addView(texto(icone, 34f, Color.rgb(255, 90, 0), true))
        if (nome.isNotEmpty()) {
            card.addView(texto(nome, 16f, Color.WHITE, true))
            card.addView(texto(resolucao, 14f, Color.RED))
        }
        val p = LinearLayout.LayoutParams(0, -2, 1f)
        p.setMargins(10, 0, 10, 0)
        card.layoutParams = p
        return card
    }

    private fun mostrarConfiguracoes() {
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
        slider.progress = resolucoes.indexOf(resolucao)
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
            Toast.makeText(this, "Resolução $resolucao salva", Toast.LENGTH_SHORT).show()
        }
        val restaurar = Button(this)
        restaurar.text = "RESTAURAR"
        restaurar.setTextColor(Color.LTGRAY)
        restaurar.background = fundo(70f)
        restaurar.setOnClickListener {
            resolucao = "1080x2400"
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
            mostrarConfiguracoes()
        }
        val p = LinearLayout.LayoutParams(-2, -2)
        p.gravity = Gravity.CENTER_HORIZONTAL
        tela.addView(interruptor, p)
        conteudo.addView(tela)
    }

    private fun barraInferior(): LinearLayout {
        val barra = LinearLayout(this)
        barra.orientation = LinearLayout.HORIZONTAL
        barra.background = fundo(70f)
        barra.setPadding(20, 15, 20, 15)
        val inicio = Button(this)
        inicio.text = "⌂"
        inicio.textSize = 26f
        inicio.setTextColor(Color.WHITE)
        inicio.background = fundo(70f, Color.WHITE)
        inicio.setOnClickListener { mostrarInicio() }
        val config = Button(this)
        config.text = "⚙"
        config.textSize = 26f
        config.setTextColor(Color.LTGRAY)
        config.background = fundo(70f)
        config.setOnClickListener { mostrarConfiguracoes() }
        barra.addView(inicio, LinearLayout.LayoutParams(0, -2, 1f))
        barra.addView(config, LinearLayout.LayoutParams(0, -2, 1f))
        return barra
    }
} 
