package pt.compostospolares.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val names = (1..4).map { "Cuba Batata $it" } + (1..8).map { "Cuba Fritadeira $it" }
    private val values = MutableList(12) { "" }
    private val temps = MutableList(12) { "" }
    private val bypasses = MutableList(12) { "" }
    private var index = 0
    private var history = JSONArray()
    private val prefs by lazy { getSharedPreferences("medicoes", MODE_PRIVATE) }
    private lateinit var body: LinearLayout
    private val yellow = Color.rgb(255,199,44)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        history = JSONArray(prefs.getString("history", "[]") ?: "[]")
        val draft = JSONArray(prefs.getString("draft", "[]") ?: "[]")
        for (i in 0 until minOf(12,draft.length())) values[i] = draft.getString(i)
        for ((key,list) in listOf("draftTemps" to temps,"draftBypasses" to bypasses)) {
            val a=JSONArray(prefs.getString(key,"[]") ?: "[]")
            for(i in 0 until minOf(12,a.length())) list[i]=a.optString(i,"")
        }
        index = prefs.getInt("index",0).coerceIn(0,12)
        showMeasurement()
    }
    private fun dp(n:Int) = (n * resources.displayMetrics.density).toInt()
    private fun base() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(23,23,23)); isFillViewport = true }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20),dp(24),dp(20),dp(24)) }
        scroll.addView(body); setContentView(scroll)
        window.statusBarColor = Color.BLACK; window.navigationBarColor = Color.BLACK
        label("COMPOSTOS POLARES",24,yellow)
    }
    private fun label(s:String,size:Int=16,color:Int=Color.WHITE) { body.addView(TextView(this).apply { text=s; textSize=size.toFloat(); setTextColor(color); setPadding(0,dp(9),0,dp(9)) }) }
    private fun button(s:String, primary:Boolean=false, action:()->Unit) { body.addView(Button(this).apply { text=s; isAllCaps=false; setTextColor(if(primary) Color.BLACK else Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(if(primary) yellow else Color.DKGRAY)); minHeight=dp(52); setOnClickListener { action() } }) }
    private fun persist() { prefs.edit().putString("draft",JSONArray(values).toString()).putString("draftTemps",JSONArray(temps).toString()).putString("draftBypasses",JSONArray(bypasses).toString()).putInt("index",index).apply() }
    private fun showMeasurement() {
        base(); button("Histórico") { showHistory() }
        if(index==12) { label("Confirmar medições",22); names.forEachIndexed { i,n -> button("$n: ${values[i]}% · Temp: ${optional(temps[i]," °C")} · Bypass: ${optional(bypasses[i])}") { index=i; persist(); showMeasurement() } }; button("Guardar registo",true) { save() }; return }
        label("Cuba ${index+1} de 12 · ${values.count { it.isNotEmpty() }} registadas")
        body.addView(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=12; progress=values.count { it.isNotEmpty() }; progressTintList=android.content.res.ColorStateList.valueOf(yellow) })
        label(names[index],28,yellow); label("Introduz o valor em percentagem")
        val field=EditText(this).apply { textSize=36f; gravity=Gravity.CENTER; hint="0,0 %"; setSingleLine(true); inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; imeOptions=EditorInfo.IME_ACTION_NEXT; setText(values[index]); selectAll() }
        body.addView(field)
        fun optionalField(title:String, initial:String):EditText {
            label(title)
            return EditText(this).apply { textSize=22f; setSingleLine(true); hint="Não registado"; inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setText(initial); body.addView(this) }
        }
        val tempField=optionalField("Temperatura (°C) — opcional",temps[index])
        val bypassField=optionalField("Bypass — opcional",bypasses[index])
        fun readOptional(f:EditText):String? {
            val raw=f.text.toString().trim().replace(',','.')
            if(raw.isEmpty()) return ""
            val n=raw.toBigDecimalOrNull()
            if(n==null || n.signum()<0) { f.error="Introduz um número válido"; return null }
            return n.toPlainString().replace('.',',')
        }
        fun capture():Boolean {
            val t=readOptional(tempField) ?: return false
            val b=readOptional(bypassField) ?: return false
            temps[index]=t; bypasses[index]=b
            return true
        }
        val next = {
            val raw=field.text.toString().trim().replace(',','.')
            val number=raw.toBigDecimalOrNull()
            if(number==null || number.signum()<0 || number>java.math.BigDecimal(100)) { field.error="Introduz um valor entre 0 e 100" }
            else if(capture()) { values[index]=number.toPlainString().replace('.',','); index++; if(index==12 && values.contains("")) index=values.indexOf(""); persist(); showMeasurement() }
        }
        field.setOnEditorActionListener { _,action,_ -> if(action==EditorInfo.IME_ACTION_NEXT){tempField.requestFocus();true}else false }
        button(if(index==11) "Concluir medição" else "Próxima cuba →",true) { next() }
        if(index>0) button("← Cuba anterior") { if(capture()) { index--; persist(); showMeasurement() } }
        if(values.none { it.isEmpty() }) button("Ver resumo") { next() }
    }
    private fun save() {
        if(values.any { it.isEmpty() }) return
        val date=SimpleDateFormat("dd/MM/yyyy HH:mm",Locale("pt","PT")).format(Date())
        val record=JSONObject().put("date",date).put("values",JSONArray(values)).put("temps",JSONArray(temps)).put("bypasses",JSONArray(bypasses))
        history.put(record); values.fill(""); temps.fill(""); bypasses.fill(""); index=0
        prefs.edit().putString("history",history.toString()).remove("draft").remove("draftTemps").remove("draftBypasses").remove("index").apply()
        showRecord(record,true)
    }
    private fun showHistory() { base(); button("Voltar à medição",true) { showMeasurement() }; label("Histórico",24); if(history.length()==0) label("Ainda não existem registos."); for(i in history.length()-1 downTo 0) { val r=history.getJSONObject(i); button(r.getString("date")) { showRecord(r,false) } } }
    private fun optional(v:String, suffix:String="") = if(v.isBlank()) "Não registado" else v+suffix
    private fun showRecord(r:JSONObject, fresh:Boolean) { base(); label(if(fresh) "Registo guardado" else "Medição",24,yellow); label(r.getString("date")); val v=r.getJSONArray("values"); val lines=names.mapIndexed { i,n -> "$n: ${v.getString(i)}%\nTemperatura: ${optional(r.optJSONArray("temps")?.optString(i,"") ?: ""," °C")}\nBypass: ${optional(r.optJSONArray("bypasses")?.optString(i,"") ?: "")}" }; lines.forEach { label(it) }; button("Partilhar resultados",true) { val intent=Intent(Intent.ACTION_SEND).apply { type="text/plain"; putExtra(Intent.EXTRA_TEXT,"Compostos Polares\n${r.getString("date")}\n${lines.joinToString("\n")}") }; startActivity(Intent.createChooser(intent,"Partilhar medição")) }; button("Histórico") { showHistory() }; button("Voltar à medição") { showMeasurement() } }
}
