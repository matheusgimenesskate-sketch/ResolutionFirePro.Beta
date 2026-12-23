package com.resolutionfirepro.app

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import rikka.shizuku.Shizuku

object ContadorFps {
    private var view: TextView? = null
    fun mostrar(context: Context) {
        if (view != null) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val tv = TextView(context)
        tv.text = "-- FPS"; tv.textSize = 15f
        tv.setTextColor(Color.RED); tv.typeface = Typeface.DEFAULT_BOLD
        val f = GradientDrawable()
        f.setColor(Color.argb(200, 0, 0, 0)); f.cornerRadius = 50f
        f.setStroke(2, Color.DKGRAY); tv.background = f
        tv.setPadding(35, 12, 35, 12)
        val p = WindowManager.LayoutParams(-2, -2,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.START; p.x = 30; p.y = 80
        wm.addView(tv, p); view = tv
    }
    fun definir(texto: String) { view?.post { view?.text = texto } }
    fun esconder(context: Context) {
        val v = view ?: return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        try { wm.removeView(v) } catch (e: Exception) {}
        view = null
    }
}

class MainActivity : Activity() {
    private lateinit var conteudo: FrameLayout
    private lateinit var barra: LinearLayout
    private var fpsAtivo = false
    private var resolucao = "800x1600"
    private var esticado = false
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
        if (fpsAtivo && Settings.canDrawOverlays(this)) ContadorFps.mostrar(this)
        vigiarApps()
        atualizarFps()
        mostrarInicio()
    }

    private fun apps() = prefs.getStringSet("apps", emptySet())?.toMutableSet() ?: mutableSetOf()

    private fun temAcessoUso(): Boolean {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun appAtual(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val agora = System.currentTimeMillis()
        val eventos = usm.queryEvents(agora - 15000, agora)
        val evento = UsageEvents.Event()
        var atual: String? = null
        while (eventos.hasNextEvent()) {
            eventos.getNextEvent(evento)
            if (evento.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) atual = evento.packageName
        }
        return atual
    }

    private fun vigiarApps() {
        Thread {
            while (true) {
                try {
                    Thread.sleep(700)
                    val atual = appAtual() ?: continue
                    val escolhidos = apps()
                    if (atual in escolhidos && !esticado) {
                        val res = prefs.getString("resolucao", "800x1600") ?: "800x1600"
                        if (comando("wm size $res")) esticado = true
                    } else if (atual !in escolhidos && esticado) {
                        if (comando("wm size reset; wm density reset")) esticado = false
                    }
                } catch (e: Exception) {}
            }
        }.start()
    }

    private fun atualizarFps() {
        Thread {
            while (true) {
                try {
                    Thread.sleep(1000)
                    if (!prefs.getBoolean("fps", false)) continue
                    val atual = appAtual()
                    if (atual == null || atual !in apps()) {
                        ContadorFps.definir("-- FPS")
                    } else {
                        ContadorFps.definir("${calcularFps(atual)} FPS")
                    }
                } catch (e: Exception) {}
            }
        }.start()
    }

    private fun calcularFps(pacote: String): Int {
        val saida = comandoSaida("dumpsys gfxinfo $pacote framestats")
        val tempos = mutableListOf<Long>()
        for (linha in saida.lines()) {
            val partes = linha.trim().split(",")
            if (partes.size < 14) continue
            val flags = partes[0].trim().toLongOrNull() ?: continue
            val concluido = partes[13].trim().toLongOrNull() ?: continue
            if (flags == 0L && concluido > 0) tempos.add(concluido)
        }
        if (tempos.isEmpty()) return 0
        val maior = tempos.max()
        return tempos.count { it > maior - 1_000_000_000L }
    }

    private fun fundo(cantos: Float, borda: Int = Color.DKGRAY): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(Color.rgb(12, 12, 12)); d.cornerRadius = cantos
        d.setStroke(2, borda); return d
    }

    private fun texto(t: String, tam: Float, cor: Int = Color.WHITE, negrito: Boolean = false): TextView {
        val tv = TextView(this)
        tv.text = t; tv.textSize = tam; tv.setTextColor(cor)
        tv.gravity = Gravity.CENTER
        if (negrito) tv.typeface = Typeface.DEFAULT_BOLD
        return tv
    }

    private fun logo(): TextView {
        val tv = TextView(this)
        val nome = SpannableString("RESOLUTION\nFIRE PRO")
        nome.setSpan(ForegroundColorSpan(Color.rgb(255, 90, 0)), 11, 15,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        tv.text = nome; tv.textSize = 44f
        tv.setTextColor(Color.WHITE); tv.typeface = Typeface.DEFAULT_BOLD
        tv.gravity = Gravity.CENTER
        tv.setPadding(0, 30, 0, 30)
        return tv
    }

    private fun mostrarInicio() {
        atualizarBarra(0); conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(45, 45, 45, 20)
        tela.addView(logo())
        val ok = try { Shizuku.pingBinder() } catch (e: Exception) { false }
        val status = texto(if (ok) "Shizuku  ✓" else "Shizuku  ✕", 20f,
            if (ok) Color.GREEN else Color.RED)
        status.background = fundo(60f, Color.WHITE)
        status.setPadding(45, 25, 45, 25)
        status.setOnClickListener {
            pedirShizuku()
            if (!temAcessoUso()) {
                Toast.makeText(this, "Ativa o acesso de uso pro Resolution Fire Pro",
                    Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        }
        tela.addView(status, LinearLayout.LayoutParams(-2, -2))
        if (!temAcessoUso()) {
            val aviso = texto("⚠ Toca no Shizuku e ativa o acesso de uso,\nsenão a tela não estica só no app", 14f, Color.YELLOW)
            aviso.setPadding(0, 25, 0, 0)
            tela.addView(aviso)
        }
        tela.addView(caixaApps())
        conteudo.addView(tela)
    }
        private fun caixaApps(): LinearLayout {
        val caixa = LinearLayout(this)
        caixa.orientation = LinearLayout.VERTICAL
        caixa.background = fundo(60f); caixa.setPadding(30, 30, 30, 30)
        val lp = LinearLayout.LayoutParams(-1, 900); lp.topMargin = 50
        caixa.layoutParams = lp
        val itens: List<String?> = apps().toList() + listOf(null)
        for (linha in itens.chunked(3)) {
            val row = LinearLayout(this); row.orientation = LinearLayout.HORIZONTAL
            for (pacote in linha) {
                if (pacote == null) row.addView(cardAdicionar()) else row.addView(cardApp(pacote))
            }
            repeat(3 - linha.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f)) }
            caixa.addView(row)
        }
        return caixa
    }

    private fun cardAdicionar(): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL; card.gravity = Gravity.CENTER
        card.background = fundo(35f); card.setPadding(15, 55, 15, 55)
        card.addView(texto("+", 55f))
        card.setOnClickListener { mostrarSeletor() }
        val p = LinearLayout.LayoutParams(0, -2, 1f); p.setMargins(10, 10, 10, 10)
        card.layoutParams = p; return card
    }

    private fun cardApp(pacote: String): FrameLayout {
        val moldura = FrameLayout(this)
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL; card.gravity = Gravity.CENTER
        card.background = fundo(35f); card.setPadding(15, 35, 15, 35)
        try {
            val info = packageManager.getApplicationInfo(pacote, 0)
            val icone = ImageView(this)
            icone.setImageDrawable(packageManager.getApplicationIcon(info))
            card.addView(icone, LinearLayout.LayoutParams(130, 130))
            card.addView(texto(packageManager.getApplicationLabel(info).toString(), 15f, Color.WHITE, true))
        } catch (e: Exception) { card.addView(texto(pacote, 13f)) }
        card.addView(texto(resolucao, 14f, Color.RED, true))
        card.setOnClickListener { aplicarEAbrir(pacote) }
        moldura.addView(card, FrameLayout.LayoutParams(-1, -2))
        val remover = texto("✕", 17f, Color.WHITE, true)
        val circulo = GradientDrawable()
        circulo.shape = GradientDrawable.OVAL
        circulo.setColor(Color.rgb(40, 40, 40)); circulo.setStroke(2, Color.GRAY)
        remover.background = circulo
        remover.setOnClickListener {
            val a = apps(); a.remove(pacote)
            prefs.edit().putStringSet("apps", a).apply(); mostrarInicio()
        }
        val rp = FrameLayout.LayoutParams(75, 75)
        rp.gravity = Gravity.TOP or Gravity.END; rp.setMargins(0, 12, 12, 0)
        moldura.addView(remover, rp)
        val p = LinearLayout.LayoutParams(0, -2, 1f); p.setMargins(10, 10, 10, 10)
        moldura.layoutParams = p; return moldura
    }

    private fun pedirShizuku(): Boolean {
        return try {
            when {
                !Shizuku.pingBinder() -> {
                    Toast.makeText(this, "Abre o Shizuku e inicia ele primeiro", Toast.LENGTH_LONG).show(); false
                }
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> true
                else -> {
                    Shizuku.requestPermission(1)
                    Toast.makeText(this, "Aceita a permissão e toca de novo", Toast.LENGTH_LONG).show(); false
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Erro no Shizuku: ${e.message}", Toast.LENGTH_LONG).show(); false
        }
    }
private fun processoShizuku(cmd: String
  ): java.lang.Process? {
        return try {
            if (!Shizuku.pingBinder()) return null
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return null
            val metodo = Shizuku::class.java.getDeclaredMethod(
                "newProcess", Array<String>::class.java,
                Array<String>::class.java, String::class.java)
            metodo.isAccessible = true
            metodo.invoke(null, arrayOf("sh", "-c", cmd), null, null) as java.lang.Process
        } catch (e: Exception) { null }
    }

    private fun comando(cmd: String): Boolean {
        val p = processoShizuku(cmd) ?: return false
        return try { p.waitFor() == 0 } catch (e: Exception) { false }
    }

    private fun comandoSaida(cmd: String): String {
        val p = processoShizuku(cmd) ?: return ""
        return try {
            val texto = p.inputStream.bufferedReader().readText()
            p.waitFor(); texto
        } catch (e: Exception) { "" }
    }

    private fun aplicarEAbrir(pacote: String) {
        if (!pedirShizuku()) return
        if (!temAcessoUso()) {
            Toast.makeText(this, "Ativa o acesso de uso primeiro", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }
        Toast.makeText(this, "Abrindo, a tela estica sozinha", Toast.LENGTH_SHORT).show()
        packageManager.getLaunchIntentForPackage(pacote)?.let { startActivity(it) }
    }
        private fun mostrarSeletor() {
        atualizarBarra(0); conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL; tela.setPadding(45, 45, 45, 20)
        tela.addView(texto("ESCOLHA O APP", 28f, Color.WHITE, true))
        val voltar = Button(this)
        voltar.text = "← Voltar"; voltar.setTextColor(Color.WHITE)
        voltar.background = fundo(60f)
        voltar.setOnClickListener { mostrarInicio() }
        tela.addView(voltar, LinearLayout.LayoutParams(-2, -2))
        val intent = Intent(Intent.ACTION_MAIN); intent.addCategory(Intent.CATEGORY_LAUNCHER)
        val ja = apps()
        val lista = packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .filter { it.activityInfo.packageName !in ja }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        val coluna = LinearLayout(this); coluna.orientation = LinearLayout.VERTICAL
        for (item in lista) {
            val pacote = item.activityInfo.packageName
            val linha = LinearLayout(this)
            linha.orientation = LinearLayout.HORIZONTAL
            linha.gravity = Gravity.CENTER_VERTICAL
            linha.background = fundo(35f); linha.setPadding(30, 25, 30, 25)
            val icone = ImageView(this)
            icone.setImageDrawable(item.loadIcon(packageManager))
            linha.addView(icone, LinearLayout.LayoutParams(110, 110))
            val nome = texto(item.loadLabel(packageManager).toString(), 18f)
            nome.gravity = Gravity.CENTER_VERTICAL; nome.setPadding(35, 0, 0, 0)
            linha.addView(nome)
            linha.setOnClickListener {
                val a = apps(); a.add(pacote)
                prefs.edit().putStringSet("apps", a).apply(); mostrarInicio()
            }
            val p = LinearLayout.LayoutParams(-1, -2); p.setMargins(0, 10, 0, 10)
            linha.layoutParams = p; coluna.addView(linha)
        }
        val rolagem = ScrollView(this); rolagem.addView(coluna)
        tela.addView(rolagem, LinearLayout.LayoutParams(-1, 0, 1f))
        conteudo.addView(tela)
    }

    private fun mostrarConfiguracoes() {
        atualizarBarra(1); conteudo.removeAllViews()
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL; tela.setPadding(45, 45, 45, 20)
        tela.addView(texto("CONFIGURAÇÕES", 34f, Color.WHITE, true))
        tela.addView(texto("ESTICAR TELA", 20f).apply { setPadding(0, 70, 0, 30) })
        val caixa = LinearLayout(this)
        caixa.orientation = LinearLayout.VERTICAL
        caixa.background = fundo(35f); caixa.setPadding(35, 45, 35, 35)
        val atual = texto("Atual: $resolucao", 16f, Color.LTGRAY)
        val slider = SeekBar(this)
        slider.max = resolucoes.size - 1
        slider.progress = resolucoes.indexOf(resolucao).coerceAtLeast(0)
        slider.progressTintList = ColorStateList.valueOf(Color.RED)
        slider.thumbTintList = ColorStateList.valueOf(Color.RED)
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progresso: Int, doUsuario: Boolean) {
                resolucao = resolucoes[progresso]; atual.text = "Atual: $resolucao"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        caixa.addView(slider)
        val rotulos = LinearLayout(this); rotulos.orientation = LinearLayout.HORIZONTAL
        for (r in resolucoes) rotulos.addView(texto(r, 11f, Color.LTGRAY), LinearLayout.LayoutParams(0, -2, 1f))
        caixa.addView(rotulos)
        caixa.addView(atual.apply { setPadding(0, 30, 0, 0) })
        tela.addView(caixa)
        val botoes = LinearLayout(this)
        botoes.orientation = LinearLayout.HORIZONTAL; botoes.setPadding(0, 50, 0, 0)
        val salvar = Button(this)
        salvar.text = "SALVAR"; salvar.setTextColor(Color.WHITE)
        salvar.background = fundo(70f, Color.WHITE)
        salvar.setOnClickListener {
            prefs.edit().putString("resolucao", resolucao).apply()
            Toast.makeText(this, "Resolução $resolucao salva", Toast.LENGTH_SHORT).show()
        }
        val restaurar = Button(this)
        restaurar.text = "RESTAURAR"; restaurar.setTextColor(Color.LTGRAY)
        restaurar.background = fundo(70f)
        restaurar.setOnClickListener {
            if (pedirShizuku()) Thread {
                val ok = comando("wm size reset; wm density reset")
                if (ok) esticado = false
                runOnUiThread {
                    Toast.makeText(this, if (ok) "Tela restaurada pro normal"
                        else "Não consegui restaurar", Toast.LENGTH_LONG).show()
                }
            }.start()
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
            if (ligado) {
                if (Settings.canDrawOverlays(this)) ContadorFps.mostrar(this)
                else {
                    Toast.makeText(this, "Permite exibir sobre outros apps e liga de novo", Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                }
            } else ContadorFps.esconder(this)
        }
        val p = LinearLayout.LayoutParams(-2, -2); p.gravity = Gravity.CENTER_HORIZONTAL
        tela.addView(interruptor, p)
        conteudo.addView(tela)
    }

    private fun atualizarBarra(ativa: Int) {
        barra.removeAllViews()
        barra.orientation = LinearLayout.HORIZONTAL; barra.gravity = Gravity.CENTER
        barra.background = fundo(120f); barra.setPadding(20, 20, 20, 20)
        barra.addView(botaoNav("⌂", ativa == 0) { mostrarInicio() })
        barra.addView(View(this), LinearLayout.LayoutParams(250, 1))
        barra.addView(botaoNav("⚙", ativa == 1) { mostrarConfiguracoes() })
    }

    private fun botaoNav(icone: String, ativo: Boolean, aoClicar: () -> Unit): TextView {
        val tv = texto(icone, 30f, if (ativo) Color.WHITE else Color.GRAY)
        val circulo = GradientDrawable()
        circulo.shape = GradientDrawable.OVAL; circulo.setColor(Color.BLACK)
        circulo.setStroke(if (ativo) 4 else 2, if (ativo) Color.WHITE else Color.DKGRAY)
        tv.background = circulo
        tv.setOnClickListener { aoClicar() }
        tv.layoutParams = LinearLayout.LayoutParams(180, 180)
        return tv
    }
}
