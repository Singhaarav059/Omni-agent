package com.omniagent
import android.accessibilityservice.*
import android.view.accessibility.*
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import java.util.concurrent.Executors
class AgentService:AccessibilityService(){
 companion object{var instance:AgentService?=null}
 private val h=Handler(Looper.getMainLooper());private val worker=Executors.newSingleThreadExecutor()
 private var gen=0;private var panel:LinearLayout?=null;private lateinit var status:TextView;private lateinit var approve:Button
 private var config:Config?=null;private var task="";private var history="";private var steps=0
 data class Node(val path:List<Int>,val sig:String,val desc:String)
 override fun onServiceConnected(){instance=this}
 override fun onAccessibilityEvent(e:AccessibilityEvent?){}
 override fun onInterrupt(){stop()}
 override fun onDestroy(){stop();instance=null;worker.shutdownNow();super.onDestroy()}
 fun stop(){gen++;config=null;panel?.let{runCatching{getSystemService(WindowManager::class.java).removeView(it)}};panel=null}
 fun start(c:Config,t:String){stop();config=c;task=t;history="";steps=0;val token=gen
 val p=LinearLayout(this).apply{orientation=1;setBackgroundColor(Color.DKGRAY);setPadding(8,8,8,8)}
 status=TextView(this).apply{setTextColor(Color.WHITE);text="Starting"};p.addView(status)
 approve=Button(this).apply{text="Approve";isEnabled=false};p.addView(approve)
 p.addView(Button(this).apply{text="Stop";setOnClickListener{stop()}})
 val lp=WindowManager.LayoutParams(360,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.END}
 getSystemService(WindowManager::class.java).addView(p,lp);panel=p;h.postDelayed({inspect(token)},1200)}
 private fun sig(n:AccessibilityNodeInfo)=listOf(n.packageName,n.className,n.viewIdResourceName,n.text,n.contentDescription).joinToString("|")
 private fun nodes():List<Node>{val out=mutableListOf<Node>();val root=rootInActiveWindow?:return out
 fun visit(n:AccessibilityNodeInfo,path:List<Int>){if(out.size>=150||path.size>30||n.isPassword||n.packageName==packageName)return
 if(n.isVisibleToUser)out.add(Node(path,sig(n),"text="+n.text?.take(200)+" desc="+n.contentDescription?.take(200)+" clickable="+n.isClickable+" editable="+n.isEditable))
 for(i in 0 until n.childCount){val ch=n.getChild(i)?:continue;visit(ch,path+i);ch.recycle()}}
 visit(root,emptyList());root.recycle();return out}
 private fun inspect(token:Int){if(token!=gen)return;val c=config?:return;if(steps>=30){status.text="Step limit reached";return};approve.isEnabled=false;status.text="Planning"
 val ns=nodes();val screen=ns.mapIndexed{i,n->"$i: "+n.desc}.joinToString("\n");val goal=task;val prior=history
 worker.execute{try{val p=Api.plan(c,goal,screen,prior);h.post{if(token==gen){val a=p.optString("action");val n=ns.getOrNull(p.optInt("id",-1));val txt=p.optString("text");status.text=a+": "+p.optString("reason")+"\n"+(n?.desc?:"")+"\n"+txt
 if(a in setOf("tap","type","back","home","swipe","wait")){approve.isEnabled=true;approve.setOnClickListener{if(token==gen){approve.isEnabled=false;val ok=when(a){"tap","type"->n?.let{act(it,a,txt)}?:false;"back"->performGlobalAction(GLOBAL_ACTION_BACK);"home"->performGlobalAction(GLOBAL_ACTION_HOME);"swipe"->swipe(p.optString("direction"));"wait"->true;else->false};steps++;history=(history+"\n"+a+" dispatched="+ok).takeLast(3000);h.postDelayed({inspect(token)},1200)}}}
 }}}catch(e:Exception){h.post{if(token==gen)status.text="API error: "+e.message}}}}
 private fun act(t:Node,a:String,txt:String):Boolean{var n=rootInActiveWindow?:return false;try{for(i in t.path){val next=n.getChild(i)?:return false;n.recycle();n=next};if(sig(n)!=t.sig||n.isPassword||n.packageName==packageName)return false
 return if(a=="type"){if(!n.isEditable)return false;n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,Bundle().apply{putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,txt.take(4000))})}else n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
 }finally{n.recycle()}}
 private fun swipe(d:String):Boolean{if(d !in setOf("up","down"))return false;val m=resources.displayMetrics;val x=m.widthPixels*.5f;val a=m.heightPixels*.75f;val b=m.heightPixels*.3f;val p=Path().apply{moveTo(x,if(d=="up")a else b);lineTo(x,if(d=="up")b else a)};return dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p,0,450)).build(),null,null)}
}