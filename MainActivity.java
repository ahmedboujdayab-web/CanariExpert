package com.canariexpert.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root, list;
    private EditText name, ring, age, notes;
    private Spinner breed, sex;
    private String photoUri = "";
    private JSONArray birds = new JSONArray();
    private final int PICK_PHOTO = 42;
    private int pad(int n) { return (int)(n * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(22,75,54));
        getWindow().setNavigationBarColor(Color.rgb(22,75,54));
        String saved = getPreferences(0).getString("birds", "[]");
        try { birds = new JSONArray(saved); } catch(Exception ignored) {}
        build();
    }
    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(Color.rgb(35,48,40)); if(bold)t.setTypeface(null,1);
        t.setPadding(0,pad(6),0,pad(6)); return t;
    }
    private EditText field(String hint) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint);
        e.setTextSize(16); e.setPadding(pad(12),pad(8),pad(12),pad(8));
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(90,130,105)));
        return e;
    }
    private Spinner spinner(String[] values) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); s.setAdapter(a); return s;
    }
    private Button button(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        b.setOnClickListener(v -> action.run()); return b;
    }
    private void build() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(1); root.setPadding(pad(18),pad(18),pad(18),pad(24));
        root.setBackgroundColor(Color.rgb(247,249,245)); scroll.addView(root); setContentView(scroll);
        TextView title = text("🐤 Canari Expert", 26, true); title.setTextColor(Color.rgb(22,75,54)); root.addView(title);
        root.addView(text("إدارة الطيور واختيار الأزواج | Gestion d’élevage",14,false));
        root.addView(text("إضافة طائر جديد / Ajouter un oiseau",20,true));
        name = field("اسم الطائر / Nom"); root.addView(name);
        ring = field("رقم الحلقة / N° de bague"); root.addView(ring);
        age = field("العمر / Âge"); root.addView(age);
        root.addView(text("السلالة / Race",15,true));
        breed = spinner(new String[]{"Padovano","Yorkshire","Frisé du Nord","Autre"}); root.addView(breed);
        root.addView(text("الجنس / Sexe",15,true));
        sex = spinner(new String[]{"غير معروف / Inconnu","ذكر / Mâle","أنثى / Femelle"}); root.addView(sex);
        notes = field("ملاحظات: النسب، اللون، الريش... / Notes"); root.addView(notes);
        root.addView(button("📷 اختيار صورة / Ajouter une photo", () -> pickPhoto()));
        root.addView(button("حفظ الطائر / Enregistrer", () -> saveBird()));
        root.addView(text("طيوري / Mes oiseaux",20,true));
        root.addView(button("تحديث القائمة / Actualiser", () -> renderBirds()));
        list = new LinearLayout(this); list.setOrientation(1); root.addView(list);
        root.addView(text("اختيار الأزواج / Sélection des couples",20,true));
        root.addView(text("هذه النسخة تحفظ بيانات الطيور محليًا. التوافق الظاهري أولي فقط؛ لا يمكن تأكيد الجنس أو النسب أو الجينات من الصور وحدها.",13,false));
        root.addView(text("Padovano: تجنّب إقران طائرين متوّجين معًا. يلزم التأكد من صفة التاج قبل التزاوج.",13,false));
        renderBirds();
    }
    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_PHOTO);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_PHOTO && resultCode==RESULT_OK && data!=null) {
            Uri u=data.getData(); if(u!=null) {
                photoUri=u.toString();
                try { getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch(Exception ignored){}
                Toast.makeText(this,"تم اختيار الصورة / Photo ajoutée",Toast.LENGTH_SHORT).show();
            }
        }
    }
    private void saveBird() {
        if(name.getText().toString().trim().isEmpty() && ring.getText().toString().trim().isEmpty()) {
            name.setError("أدخل اسمًا أو رقم الحلقة"); return;
        }
        try {
            JSONObject o=new JSONObject();
            o.put("name",name.getText().toString()); o.put("ring",ring.getText().toString());
            o.put("age",age.getText().toString()); o.put("breed",breed.getSelectedItem().toString());
            o.put("sex",sex.getSelectedItem().toString()); o.put("notes",notes.getText().toString()); o.put("photo",photoUri);
            birds.put(o); getPreferences(0).edit().putString("birds",birds.toString()).apply();
            name.setText(""); ring.setText(""); age.setText(""); notes.setText(""); photoUri="";
            renderBirds(); Toast.makeText(this,"تم حفظ الطائر",Toast.LENGTH_SHORT).show();
        } catch(Exception e) { Toast.makeText(this,"تعذر الحفظ",Toast.LENGTH_SHORT).show(); }
    }
    private void renderBirds() {
        if(list==null)return; list.removeAllViews();
        if(birds.length()==0){ list.addView(text("لا توجد طيور مسجلة بعد.",14,false)); return; }
        for(int i=birds.length()-1;i>=0;i--) {
            JSONObject o=birds.optJSONObject(i); if(o==null)continue;
            String line=(i+1)+". "+o.optString("name")+" | "+o.optString("breed")+"\n"+
                o.optString("sex")+" | الحلقة: "+o.optString("ring")+"\n"+o.optString("notes");
            LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setPadding(pad(12),pad(8),pad(12),pad(8));
            card.setBackgroundColor(Color.WHITE); TextView t=text(line,14,false); card.addView(t);
            if(!o.optString("photo").isEmpty()) {
                ImageView img=new ImageView(this); img.setImageURI(Uri.parse(o.optString("photo")));
                img.setAdjustViewBounds(true); img.setMaxHeight(pad(150)); card.addView(img);
            }
            list.addView(card); View gap=new View(this); gap.setMinimumHeight(pad(8)); list.addView(gap);
        }
    }
}
