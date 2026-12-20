package com.omniagent
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import android.text.InputType
class MainActivity:Activity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
 val l=LinearLayout(this).apply{orientation=1;setPadding(24,24,24,24)};setContentView(ScrollView(this).apply{addView(l)})
 fun field(h:String,v:String="")=EditText(this).apply{hint=h;setText(v);l.addView(this)}
 fun button(t:String,f:()->Unit){l.addView(Button(this).apply{text=t;setOnClickListener{f()}})}
 l.addView(TextView(this).apply{text="OmniAgent — screen text is sent to your selected provider. Approve each action."})
 val names=arrayOf("OpenRouter","Claude","OpenAI","Gemini","DeepSeek","Groq","Custom")
 val urls=arrayOf("https://openrouter.ai/api/v1/chat/completions","https://api.anthropic.com/v1/messages","https://api.openai.com/v1/chat/completions","https://generativelanguage.googleapis.com/v1beta/openai/chat/completions","https://api.deepseek.com/chat/completions","https://api.groq.com/openai/v1/chat/completions","")
 val models=arrayOf("anthropic/claude-sonnet-4","claude-sonnet-4-6","gpt-4.1-mini","gemini-2.5-flash","deepseek-chat","llama-3.3-70b-versatile","")
 val s=Spinner(this);s.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,names);l.addView(s)
 val e=field("HTTPS endpoint");val m=field("Model");val k=field("API key");k.inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
 s.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:AdapterView<*>?){};override fun onItemSelected(p:AdapterView<*>?,v:android.view.View?,i:Int,id:Long){e.setText(urls[i]);m.setText(models[i])}}
 val task=field("Task");button("Enable accessibility"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
 button("Start"){val a=AgentService.instance;if(a==null||!e.text.toString().startsWith("https://")||m.text.isBlank()||task.text.isBlank())Toast.makeText(this,"Enable service and fill fields",Toast.LENGTH_LONG).show() else {a.start(Config(e.text.toString(),m.text.toString(),k.text.toString(),s.selectedItemPosition==1),task.text.toString());moveTaskToBack(true)}}
 button("Stop"){AgentService.instance?.stop()}
 }
}