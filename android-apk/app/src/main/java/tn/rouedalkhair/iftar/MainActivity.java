package tn.rouedalkhair.iftar;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.*;

public class MainActivity extends Activity {
    private static final String URL="https://srfwrnqeywlpvraysedr.supabase.co";
    private static final String KEY="sb_publishable_k93k2yPmVMBUxRuyWRTDig_9VVPsdMM";
    private static final String PREF="iftar_native_session";
    private final OkHttpClient http=new OkHttpClient();
    private SharedPreferences prefs;
    private LinearLayout root;
    private String accessToken="";
    private int navy=Color.rgb(7,29,56), blue=Color.rgb(25,83,128), ink=Color.rgb(16,43,73);
    private int muted=Color.rgb(125,147,168);

    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(navy);getWindow().setNavigationBarColor(navy);prefs=getSharedPreferences(PREF,MODE_PRIVATE);accessToken=prefs.getString("token","");if(!accessToken.isEmpty())checkStaff();else showLogin();}

    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.RIGHT);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,4,0,4);return t;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return l;}
    private void base(){root=column();root.setBackgroundColor(Color.rgb(232,242,251));ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.addView(root);setContentView(sc);}
    private void pad(View v,int a){v.setPadding(a,a,a,a);}
    private void showLogin(){
        base();LinearLayout card=column();card.setPadding(25,28,25,28);card.setBackground(bg(Color.WHITE,34));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(20,90,20,25);root.addView(card,cp);
        TextView logo=text("RK",23,Color.rgb(230,189,105),true);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(navy,24));card.addView(logo,new LinearLayout.LayoutParams(62,62));
        TextView title=text("إفطار صائم 15",26,ink,true);title.setPadding(0,22,0,2);card.addView(title);
        card.addView(text("جمعية رواد الخير · فضاء فريق التوزيع",13,muted,false));
        TextView heading=text("تسجيل الدخول",21,ink,true);heading.setPadding(0,30,0,12);card.addView(heading);
        EditText email=field("البريد الإلكتروني");email.setInputType(33);card.addView(email);
        EditText pass=field("كلمة المرور");pass.setInputType(129);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=12;card.addView(pass,pp);
        Button login=button("دخول إلى النظام");LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,56);bp.topMargin=22;card.addView(login,bp);
        TextView status=text("",13,Color.RED,false);status.setPadding(0,12,0,0);card.addView(status);
        login.setOnClickListener(v->{String e=email.getText().toString().trim(),p=pass.getText().toString();if(e.isEmpty()||p.isEmpty()){status.setText("أدخل البريد الإلكتروني وكلمة المرور.");return;}login.setEnabled(false);status.setTextColor(blue);status.setText("جاري التحقق من الحساب…");authenticate(e,p,status,login);});
    }
    private EditText field(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(15);e.setHint(hint);e.setPadding(16,10,16,10);e.setTextColor(ink);e.setHintTextColor(muted);e.setBackground(bg(Color.rgb(246,250,254),16));return e;}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextColor(Color.WHITE);b.setTextSize(14);b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(bg(blue,18));return b;}
    private void authenticate(String email,String password,TextView status,Button btn){
        try{JSONObject body=new JSONObject().put("email",email).put("password",password);Request req=new Request.Builder().url(URL+"/auth/v1/token?grant_type=password").addHeader("apikey",KEY).addHeader("Content-Type","application/json").post(RequestBody.create(body.toString(),MediaType.parse("application/json"))).build();
            http.newCall(req).enqueue(new Callback(){public void onFailure(Call c,IOException e){runOnUiThread(()->{status.setText("تعذّر الاتصال. تحقق من الإنترنت.");btn.setEnabled(true);});}
            public void onResponse(Call c,Response r)throws IOException{String raw=r.body()!=null?r.body().string():"";try{JSONObject o=new JSONObject(raw);if(!r.isSuccessful())throw new Exception(o.optString("msg",o.optString("message","بيانات الدخول غير صحيحة.")));String token=o.getString("access_token"),uid=o.getJSONObject("user").getString("id");prefs.edit().putString("token",token).putString("uid",uid).apply();accessToken=token;runOnUiThread(()->checkStaff());}catch(Exception ex){runOnUiThread(()->{status.setText(ex.getMessage());btn.setEnabled(true);});}finally{r.close();}}});
        }catch(Exception e){status.setText("تعذّر تجهيز طلب الدخول.");btn.setEnabled(true);}
    }
    private void checkStaff(){
        String uid=prefs.getString("uid","");if(uid.isEmpty()){showLogin();return;}
        Request req=new Request.Builder().url(URL+"/rest/v1/iftar_staff?select=role,active&user_id=eq."+uid+"&limit=1").addHeader("apikey",KEY).addHeader("Authorization","Bearer "+accessToken).get().build();
        http.newCall(req).enqueue(new Callback(){public void onFailure(Call c,IOException e){runOnUiThread(()->showMessage("تعذّر الاتصال بقاعدة البيانات. أعد المحاولة."));}
        public void onResponse(Call c,Response r)throws IOException{String raw=r.body()!=null?r.body().string():"";try{JSONArray arr=new JSONArray(raw);if(!r.isSuccessful()||arr.length()==0||!arr.getJSONObject(0).optBoolean("active")||!(arr.getJSONObject(0).optString("role").equals("admin")||arr.getJSONObject(0).optString("role").equals("volunteer"))){prefs.edit().clear().apply();runOnUiThread(()->showLoginError("هذا الحساب غير مفعّل ضمن فريق التوزيع."));return;}runOnUiThread(()->showDashboard());}catch(Exception e){runOnUiThread(()->showMessage("تعذّر التحقق من صلاحيات الحساب."));}finally{r.close();}}});
    }
    private void showLoginError(String message){showLogin();Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void showMessage(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void showDashboard(){
        base();LinearLayout header=column();header.setPadding(24,26,24,26);header.setBackground(bg(navy,0));root.addView(header);
        LinearLayout top=row();header.addView(top);TextView logo=text("RK",20,Color.rgb(238,202,126),true);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(Color.rgb(27,66,101),18));top.addView(logo,new LinearLayout.LayoutParams(52,52));
        LinearLayout names=column();LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.setMargins(12,0,0,0);top.addView(names,np);names.addView(text("إفطار صائم 15",22,Color.WHITE,true));names.addView(text("جمعية رواد الخير",12,Color.rgb(203,222,239),false));
        Button logout=new Button(this);logout.setText("خروج");logout.setTextColor(Color.WHITE);logout.setTextSize(12);logout.setAllCaps(false);logout.setBackground(bg(Color.rgb(35,75,110),15));top.addView(logout);logout.setOnClickListener(v->{prefs.edit().clear().apply();accessToken="";showLogin();});
        TextView welcome=text("لوحة القيادة",23,ink,true);welcome.setPadding(22,25,22,5);root.addView(welcome);TextView sub=text("ملخّص عمليات التسجيل والتوزيع",13,muted,false);sub.setPadding(22,0,22,16);root.addView(sub);
        LinearLayout stats=row();stats.setPadding(12,4,12,8);root.addView(stats);String[] labels={"المنتفعون","الوجبات المخصصة","تم تسليمها","المتبقية"};String[] vals={"—","—","—","—"};for(int i=0;i<4;i++){LinearLayout c=column();c.setPadding(12,17,12,17);c.setBackground(bg(Color.WHITE,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(4,0,4,0);stats.addView(c,lp);TextView val=text(vals[i],24,blue,true);val.setGravity(Gravity.CENTER);c.addView(val);TextView lab=text(labels[i],10,muted,true);lab.setGravity(Gravity.CENTER);c.addView(lab);}
        LinearLayout actions=column();actions.setPadding(18,20,18,20);actions.setBackground(bg(Color.WHITE,25));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(16,12,16,12);root.addView(actions,ap);actions.addView(text("الخدمات",19,ink,true));
        addAction(actions,"▦","مسح QR للتوزيع","تأكيد تسليم الوجبات");addAction(actions,"＋","تسجيل منتفع جديد","تخصيص بطاقة QR للمستفيد");addAction(actions,"☷","قائمة المنتفعين","بحث ومتابعة الحالات");
        TextView note=text("نسخة Android Native بـ Java · متصلة بقاعدة بيانات الجمعية",11,muted,false);note.setGravity(Gravity.CENTER);note.setPadding(12,22,12,30);root.addView(note);
        loadStats(stats);
    }
    private void addAction(LinearLayout parent,String icon,String title,String desc){LinearLayout item=row();item.setPadding(15,15,15,15);item.setBackground(bg(Color.rgb(242,248,253),18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=12;parent.addView(item,p);TextView ic=text(icon,25,blue,true);ic.setGravity(Gravity.CENTER);ic.setBackground(bg(Color.WHITE,15));item.addView(ic,new LinearLayout.LayoutParams(52,52));LinearLayout labels=column();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(12,0,0,0);item.addView(labels,lp);labels.addView(text(title,15,ink,true));labels.addView(text(desc,11,muted,false));}
    private void loadStats(LinearLayout stats){
        Request req=new Request.Builder().url(URL+"/rest/v1/iftar_people?select=meals_allocated,meals_delivered").addHeader("apikey",KEY).addHeader("Authorization","Bearer "+accessToken).get().build();
        http.newCall(req).enqueue(new Callback(){public void onFailure(Call c,IOException e){}public void onResponse(Call c,Response r)throws IOException{String raw=r.body()!=null?r.body().string():"";try{JSONArray arr=new JSONArray(raw);int alloc=0,del=0;for(int i=0;i<arr.length();i++){JSONObject p=arr.getJSONObject(i);alloc+=p.optInt("meals_allocated");del+=p.optInt("meals_delivered");}final String[] v={String.valueOf(arr.length()),String.valueOf(alloc),String.valueOf(del),String.valueOf(alloc-del)};runOnUiThread(()->{for(int i=0;i<4&&i<stats.getChildCount();i++){LinearLayout c=(LinearLayout)stats.getChildAt(i);((TextView)c.getChildAt(0)).setText(v[i]);}});}catch(Exception e){runOnUiThread(()->showMessage("تعذّر تحميل الإحصائيات."));}finally{r.close();}}});
    }
}
