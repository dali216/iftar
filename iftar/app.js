/* Iftar Saem 15 — standalone application */
const SUPABASE_URL="https://iimzsfbkgugbqkipsdih.supabase.co";
const SUPABASE_ANON_KEY="sb_publishable_JFAxVtAkqUWJ1XSmhk7TZw_xPyT13dY";
const db=window.supabase.createClient(SUPABASE_URL,SUPABASE_ANON_KEY,{auth:{persistSession:true,autoRefreshToken:true,detectSessionInUrl:true}});
const $=id=>document.getElementById(id);
let scanner=null, scanning=false, busy=false, currentPayload=null, currentPerson=null, people=[];
function esc(v){return String(v??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));}
function msg(id,text,type=""){const e=$(id);e.className="message "+type;e.textContent=text;}
function show(id,on=true){$(id).classList.toggle("hidden",!on);}
async function checkAdmin(){
 const {data:{session}}=await db.auth.getSession();
 if(!session){show("loginView");show("appView",false);return;}
 const {data:profile,error}=await db.from("profiles").select("role").eq("id",session.user.id).maybeSingle();
 if(error||!profile||profile.role!=="admin"){await db.auth.signOut();show("loginView");msg("loginMsg","هذا الحساب ليس لديه صلاحية إدارة.","err");return;}
 show("loginView",false);show("appView");await loadPeople();
}
async function loadPeople(){
 const {data,error}=await db.from("iftar_people").select("*").order("created_at",{ascending:false});
 if(error){msg("tableMsg","تعذّر تحميل البيانات: "+error.message,"err");return;}
 people=data||[];render();
}
function render(){
 const allocated=people.reduce((s,p)=>s+Number(p.meals_allocated),0),delivered=people.reduce((s,p)=>s+Number(p.meals_delivered),0);
 $("sPeople").textContent=people.length;$("sAllocated").textContent=allocated;$("sDelivered").textContent=delivered;$("sRemaining").textContent=allocated-delivered;
 const q=$("searchInput").value.trim().toLowerCase();
 const list=people.filter(p=>[p.full_name,p.phone,p.zone].join(" ").toLowerCase().includes(q));
 $("peopleTable").innerHTML=list.map(p=>{const done=Number(p.meals_delivered)>=Number(p.meals_allocated);return '<tr><td><b>'+esc(p.full_name)+'</b></td><td>'+esc(p.phone||"—")+'</td><td>'+esc(p.zone||"—")+'</td><td>'+p.meals_allocated+'</td><td>'+p.meals_delivered+'</td><td><span class="pill '+(done?"done":"")+'">'+(done?"اكتمل التسليم":(p.meals_delivered?"تسليم جزئي":"في الانتظار"))+'</span></td></tr>';}).join("")||'<tr><td colspan="6">لا توجد نتائج.</td></tr>';
}
function scanned(payload){
 currentPayload=payload;currentPerson=null;$("payloadText").textContent=payload;show("payloadBox");show("personPanel",false);show("registerPanel",false);
}
async function handleScan(decoded){
 if(busy)return;busy=true;
 try{
  const payload=String(decoded||"").trim();
  if(!payload){msg("scanMsg","الرمز غير صالح.","err");return;}
  scanned(payload);msg("scanMsg","تمت قراءة الرمز، جاري البحث...");
  const {data,error}=await db.from("iftar_people").select("*").eq("qr_payload",payload).maybeSingle();
  if(error){msg("scanMsg","خطأ في البحث: "+error.message,"err");return;}
  if(data){displayPerson(data);msg("scanMsg","تم العثور على المنتفع.","ok");}
  else{show("registerPanel");msg("scanMsg","هذا الرمز غير مسجّل. أدخل بيانات المنتفع.","ok");}
 }finally{setTimeout(()=>busy=false,1200);}
}
function displayPerson(p){
 currentPerson=p;show("registerPanel",false);show("personPanel");
 const remaining=Number(p.meals_allocated)-Number(p.meals_delivered);
 const last=p.last_delivery_at?new Date(p.last_delivery_at):null;
 const hoursSince=last?(Date.now()-last.getTime())/3600000:Infinity;
 const blocked=hoursSince<12;
 const status=$("deliveryStatus");
 if(status){
  status.className="record "+(blocked?"delivery-red":"delivery-green");
  status.innerHTML=blocked
   ? "<strong>تنبيه: تم تسليم وجبة لهذا المنتفع خلال آخر 12 ساعة.</strong><p>آخر تسليم: "+esc(last.toLocaleString("ar-TN"))+"</p><p>باقي تقريباً "+Math.ceil(12-hoursSince)+" ساعة قبل السماح بتسليم جديد.</p>"
   : "<strong>مسموح بالتسليم</strong><p>لم يتم تسجيل تسليم خلال آخر 12 ساعة.</p>";
 }
 $("personInfo").innerHTML='<p><strong>الاسم:</strong> '+esc(p.full_name)+'</p><p><strong>الهاتف:</strong> '+esc(p.phone||"—")+'</p><p><strong>المنطقة:</strong> '+esc(p.zone||"—")+'</p><p><strong>المخصص:</strong> '+p.meals_allocated+' وجبة</p><p><strong>المسلّم:</strong> '+p.meals_delivered+' وجبة</p><p><strong>المتبقي:</strong> '+remaining+' وجبة</p>';
 $("deliverAmount").max=remaining;$("deliverAmount").value=remaining?1:0;$("deliverAmount").disabled=remaining<=0||blocked;$("deliverBtn").disabled=remaining<=0||blocked;
 msg("deliverMsg",blocked?"التسليم موقوف مؤقتاً بسبب قاعدة 12 ساعة.":(remaining?"تأكد من العدد قبل تسجيل التسليم.":"تم تسليم كامل الوجبات لهذا المنتفع."),blocked?"err":"");
}
$("loginForm").addEventListener("submit",async e=>{
 e.preventDefault();$("loginBtn").disabled=true;msg("loginMsg","جاري تسجيل الدخول...");
 const {error}=await db.auth.signInWithPassword({email:$("email").value.trim(),password:$("password").value});
 $("loginBtn").disabled=false;if(error){msg("loginMsg","تعذّر الدخول: "+error.message,"err");return;}await checkAdmin();
});
$("logoutBtn").onclick=async()=>{await stopCamera();await db.auth.signOut();show("appView",false);show("loginView");};
$("registerForm").addEventListener("submit",async e=>{
 e.preventDefault();if(!currentPayload)return;
 $("savePersonBtn").disabled=true;msg("registerMsg","جاري الحفظ...");
 const {data:{user}}=await db.auth.getUser();
 const row={qr_payload:currentPayload,full_name:$("personName").value.trim(),phone:$("personPhone").value.trim()||null,meals_allocated:Number($("personMeals").value),meals_delivered:0,zone:$("personZone").value.trim()||null,created_by:user.id};
 const {data,error}=await db.from("iftar_people").insert(row).select().single();
 $("savePersonBtn").disabled=false;
 if(error){msg("registerMsg","فشل الحفظ: "+error.message,"err");return;}
 await loadPeople();displayPerson(data);msg("registerMsg","تم تسجيل المنتفع وربطه بالـ QR الموجود.","ok");
});
$("deliverBtn").onclick=async()=>{
 if(!currentPerson)return;
 const last=currentPerson.last_delivery_at?new Date(currentPerson.last_delivery_at):null;
 if(last && Date.now()-last.getTime()<12*60*60*1000){displayPerson(currentPerson);msg("deliverMsg","ممنوع تسجيل تسليم جديد قبل مرور 12 ساعة على آخر تسليم.","err");return;}
 const amount=Number($("deliverAmount").value),remaining=Number(currentPerson.meals_allocated)-Number(currentPerson.meals_delivered);
 if(!Number.isInteger(amount)||amount<1||amount>remaining){msg("deliverMsg","أدخل عددًا صحيحًا لا يتجاوز الوجبات المتبقية.","err");return;}
 $("deliverBtn").disabled=true;
 const next=Number(currentPerson.meals_delivered)+amount;
 const deliveredAt=new Date().toISOString();
 const {data,error}=await db.from("iftar_people").update({meals_delivered:next,last_delivery_at:deliveredAt}).eq("id",currentPerson.id).eq("meals_delivered",currentPerson.meals_delivered).select().maybeSingle();
 $("deliverBtn").disabled=false;
 if(error||!data){msg("deliverMsg",error?"فشل تسجيل التسليم: "+error.message:"تم تحديث السجل من جهاز آخر. أعد مسح الرمز.","err");return;}
 const {data:{user}}=await db.auth.getUser();
 const {error:logError}=await db.from("iftar_delivery_log").insert({person_id:currentPerson.id,quantity:amount,delivered_at:deliveredAt,delivered_by:user.id});
 if(logError){msg("deliverMsg","تم تحديث العدد لكن تعذّر حفظ سجل العملية: "+logError.message,"err");}
 await loadPeople();displayPerson(data);msg("deliverMsg","تم تسجيل تسليم "+amount+" وجبة.","ok");
};
$("startBtn").onclick=async()=>{
 if(scanning)return;
 try{scanner=new Html5Qrcode("reader");await scanner.start({facingMode:"environment"},{fps:10,qrbox:{width:245,height:245}},handleScan,()=>{});scanning=true;$("startBtn").disabled=true;$("stopBtn").disabled=false;msg("scanMsg","الكاميرا جاهزة. وجّهها نحو QR.");}
 catch(e){msg("scanMsg","تعذّر تشغيل الكاميرا. تأكد من HTTPS ومنح صلاحية الكاميرا.","err");}
};
async function stopCamera(){if(scanner&&scanning){await scanner.stop();await scanner.clear();}scanning=false;$("startBtn").disabled=false;$("stopBtn").disabled=true;}
$("stopBtn").onclick=stopCamera;$("hidePersonBtn").onclick=()=>show("personPanel",false);$("refreshBtn").onclick=loadPeople;$("searchInput").addEventListener("input",render);
checkAdmin();
